package org.example.service;

import org.example.dto.CreateTicketRequest;
import org.example.dto.PageResult;
import org.example.dto.TicketActionRequest;
import org.example.dto.TicketApprovalLogVO;
import org.example.dto.TicketVO;
import org.example.entity.OrderEntity;
import org.example.entity.TicketApprovalLogEntity;
import org.example.entity.TicketEntity;
import org.example.repository.OrderRepository;
import org.example.repository.TicketApprovalLogRepository;
import org.example.repository.TicketRepository;
import org.example.security.UserContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import javax.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TicketService {

    public static final String STATUS_CREATED = "已创建";
    public static final String STATUS_APPROVING = "审批中";
    public static final String STATUS_APPROVED = "审批完毕";
    public static final String STATUS_OPERATING = "操作中";
    public static final String STATUS_DONE = "操作完毕";

    private static final Set<String> ALLOWED_TYPES = new HashSet<String>(
            Arrays.asList("打款", "瑕疵", "补发", "退货")
    );

    private final TicketRepository ticketRepository;
    private final OrderRepository orderRepository;
    private final TicketApprovalLogRepository approvalLogRepository;

    public TicketService(TicketRepository ticketRepository,
                         OrderRepository orderRepository,
                         TicketApprovalLogRepository approvalLogRepository) {
        this.ticketRepository = ticketRepository;
        this.orderRepository = orderRepository;
        this.approvalLogRepository = approvalLogRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<TicketVO> listTickets(String ticketNo, String orderId, String ticketStatus,
                                            String platformName, String shopName, int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        UserContext.LoginUser current = UserContext.getCurrentUser();
        Specification<TicketEntity> spec = buildSpec(
                current, ticketNo, orderId, ticketStatus, platformName, shopName);
        Page<TicketEntity> result = ticketRepository.findAll(spec, pageable);

        List<TicketVO> list = new ArrayList<TicketVO>();
        for (TicketEntity entity : result.getContent()) {
            list.add(toVO(entity));
        }
        return new PageResult<TicketVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public List<TicketApprovalLogVO> listApprovalTimeline(Long ticketId) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        List<TicketApprovalLogEntity> logs =
                approvalLogRepository.findByTicketIdOrderByCreatedAtAscLogIdAsc(ticket.getTicketId());
        List<TicketApprovalLogVO> result = new ArrayList<TicketApprovalLogVO>();
        for (TicketApprovalLogEntity log : logs) {
            result.add(toLogVO(log));
        }
        return result;
    }

    @Transactional
    public TicketVO createTicket(CreateTicketRequest request) {
        if (request.getOrderId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单ID不能为空");
        }
        if (!StringUtils.hasText(request.getTicketType()) || !ALLOWED_TYPES.contains(request.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "工单类型无效，可选：打款/瑕疵/补发/退货");
        }

        UserContext.LoginUser current = UserContext.getCurrentUser();
        Long tenantId = current.getTenantId();
        OrderEntity order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));
        if (!tenantId.equals(order.getMerchantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他租户的订单");
        }

        TicketEntity entity = new TicketEntity();
        entity.setTicketNo(generateTicketNo());
        entity.setTenantId(tenantId);
        entity.setCreatorUserId(current.getUserId());
        entity.setCreatorName(current.getDisplayName());
        entity.setOrderId(order.getOrderId());
        entity.setOrderItemId(request.getOrderItemId());
        entity.setTicketType(request.getTicketType());
        entity.setTicketStatus(STATUS_CREATED);
        entity.setReason(request.getReason());
        entity.setRemark(request.getRemark());
        entity.setAmount(request.getAmount());
        entity.setHandlerName(current.getDisplayName());
        entity.setMerchantId(order.getMerchantId());
        entity.setMerchantName(order.getMerchantName());
        entity.setShopId(order.getShopId());
        entity.setShopName(order.getShopName());
        entity.setPlatformId(order.getPlatformId());
        entity.setPlatformName(order.getPlatformName());
        entity.setBuyerName(order.getBuyerName());

        TicketEntity saved = ticketRepository.save(entity);
        TicketActionRequest createLogReq = new TicketActionRequest();
        createLogReq.setRemark(request.getRemark());
        writeLog(saved, "创建工单", null, STATUS_CREATED, createLogReq);
        return toVO(saved);
    }

    @Transactional
    public TicketVO submitApproval(Long ticketId, TicketActionRequest request) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_CREATED, "仅「已创建」工单可发起审批");
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_APPROVING);
        appendRemark(ticket, request, "发起审批");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "发起审批", from, STATUS_APPROVING, request);
        return toVO(saved);
    }

    @Transactional
    public TicketVO approve(Long ticketId, TicketActionRequest request) {
        requireMainAccount();
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVING, "仅「审批中」工单可通过审批");
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_APPROVED);
        ticket.setApprovedAt(LocalDateTime.now());
        appendRemark(ticket, request, "审批通过");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "审批通过", from, STATUS_APPROVED, request);
        return toVO(saved);
    }

    @Transactional
    public TicketVO reject(Long ticketId, TicketActionRequest request) {
        requireMainAccount();
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVING, "仅「审批中」工单可驳回");
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_CREATED);
        ticket.setApprovedAt(null);
        appendRemark(ticket, request, "审批驳回");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "审批驳回", from, STATUS_CREATED, request);
        return toVO(saved);
    }

    @Transactional
    public TicketVO startOperation(Long ticketId, TicketActionRequest request) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVED, "仅「审批完毕」工单可开始操作");
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_OPERATING);
        ticket.setHandlerName(UserContext.getCurrentUser().getDisplayName());
        appendRemark(ticket, request, "开始操作");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "开始操作", from, STATUS_OPERATING, request);
        return toVO(saved);
    }

    @Transactional
    public TicketVO completeOperation(Long ticketId, TicketActionRequest request) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_OPERATING, "仅「操作中」工单可操作完毕");
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_DONE);
        appendRemark(ticket, request, "操作完毕");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "操作完毕", from, STATUS_DONE, request);
        return toVO(saved);
    }

    private void writeLog(TicketEntity ticket, String action, String fromStatus, String toStatus,
                          TicketActionRequest request) {
        UserContext.LoginUser current = UserContext.getCurrentUser();
        TicketApprovalLogEntity log = new TicketApprovalLogEntity();
        log.setTicketId(ticket.getTicketId());
        log.setTenantId(ticket.getTenantId());
        log.setAction(action);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setOperatorUserId(current.getUserId());
        log.setOperatorName(current.getDisplayName());
        log.setOperatorAccountType(current.getAccountType());
        if (request != null && StringUtils.hasText(request.getRemark())) {
            log.setRemark(request.getRemark().trim());
        }
        approvalLogRepository.save(log);
    }

    /**
     * 主账号：同租户全部工单；子账号：仅自己创建的工单。
     */
    private TicketEntity getAccessibleTicket(Long ticketId) {
        TicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "工单不存在"));
        UserContext.LoginUser current = UserContext.getCurrentUser();
        if (!current.getTenantId().equals(ticket.getTenantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他租户的工单");
        }
        if (!"MAIN".equals(current.getAccountType())
                && (ticket.getCreatorUserId() == null || !current.getUserId().equals(ticket.getCreatorUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "子账号仅可查看/操作自己创建的工单");
        }
        return ticket;
    }

    private void assertStatus(TicketEntity ticket, String expected, String message) {
        if (!expected.equals(ticket.getTicketStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message + "，当前状态：" + ticket.getTicketStatus());
        }
    }

    private void requireMainAccount() {
        if (!"MAIN".equals(UserContext.getCurrentUser().getAccountType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "子账号不可以审批，仅主账号可审批");
        }
    }

    private void appendRemark(TicketEntity ticket, TicketActionRequest request, String action) {
        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasText(ticket.getRemark())) {
            sb.append(ticket.getRemark()).append(" | ");
        }
        sb.append(action).append(" by ").append(UserContext.getCurrentUser().getDisplayName());
        if (request != null && StringUtils.hasText(request.getRemark())) {
            sb.append("：").append(request.getRemark().trim());
        }
        String text = sb.toString();
        if (text.length() > 512) {
            text = text.substring(text.length() - 512);
        }
        ticket.setRemark(text);
    }

    private Specification<TicketEntity> buildSpec(final UserContext.LoginUser current,
                                                  final String ticketNo, final String orderId,
                                                  final String ticketStatus, final String platformName,
                                                  final String shopName) {
        return new Specification<TicketEntity>() {
            @Override
            public Predicate toPredicate(javax.persistence.criteria.Root<TicketEntity> root,
                                         javax.persistence.criteria.CriteriaQuery<?> query,
                                         javax.persistence.criteria.CriteriaBuilder cb) {
                List<Predicate> predicates = new ArrayList<Predicate>();
                predicates.add(cb.equal(root.get("tenantId"), current.getTenantId()));
                // 子账号只能看自己的工单；主账号看同租户全部
                if (!"MAIN".equals(current.getAccountType())) {
                    predicates.add(cb.equal(root.get("creatorUserId"), current.getUserId()));
                }
                if (StringUtils.hasText(ticketNo)) {
                    predicates.add(cb.like(root.get("ticketNo"), "%" + ticketNo.trim() + "%"));
                }
                if (StringUtils.hasText(orderId)) {
                    String keyword = orderId.trim();
                    try {
                        predicates.add(cb.equal(root.get("orderId"), Long.valueOf(keyword)));
                    } catch (NumberFormatException ex) {
                        predicates.add(cb.disjunction());
                    }
                }
                if (StringUtils.hasText(ticketStatus)) {
                    predicates.add(cb.equal(root.get("ticketStatus"), ticketStatus.trim()));
                }
                if (StringUtils.hasText(platformName)) {
                    predicates.add(cb.like(root.get("platformName"), "%" + platformName.trim() + "%"));
                }
                if (StringUtils.hasText(shopName)) {
                    String keyword = shopName.trim();
                    try {
                        Long shopId = Long.valueOf(keyword);
                        predicates.add(cb.or(
                                cb.equal(root.get("shopId"), shopId),
                                cb.like(root.get("shopName"), "%" + keyword + "%")
                        ));
                    } catch (NumberFormatException ex) {
                        predicates.add(cb.like(root.get("shopName"), "%" + keyword + "%"));
                    }
                }
                return cb.and(predicates.toArray(new Predicate[0]));
            }
        };
    }

    private String generateTicketNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int rand = ThreadLocalRandom.current().nextInt(100, 999);
        return "TK" + time + rand;
    }

    private TicketVO toVO(TicketEntity entity) {
        TicketVO vo = new TicketVO();
        vo.setTicketId(entity.getTicketId());
        vo.setTicketNo(entity.getTicketNo());
        vo.setTenantId(entity.getTenantId());
        vo.setOrderId(entity.getOrderId());
        vo.setOrderItemId(entity.getOrderItemId());
        vo.setTicketType(entity.getTicketType());
        vo.setTicketStatus(entity.getTicketStatus());
        vo.setReason(entity.getReason());
        vo.setRemark(entity.getRemark());
        vo.setAmount(entity.getAmount());
        vo.setHandlerName(entity.getHandlerName());
        vo.setMerchantId(entity.getMerchantId());
        vo.setMerchantName(entity.getMerchantName());
        vo.setShopId(entity.getShopId());
        vo.setShopName(entity.getShopName());
        vo.setPlatformId(entity.getPlatformId());
        vo.setPlatformName(entity.getPlatformName());
        vo.setBuyerName(entity.getBuyerName());
        vo.setCreatorUserId(entity.getCreatorUserId());
        vo.setCreatorName(entity.getCreatorName());
        vo.setCreatedAt(entity.getCreatedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        vo.setApprovedAt(entity.getApprovedAt());
        return vo;
    }

    private TicketApprovalLogVO toLogVO(TicketApprovalLogEntity entity) {
        TicketApprovalLogVO vo = new TicketApprovalLogVO();
        vo.setLogId(entity.getLogId());
        vo.setTicketId(entity.getTicketId());
        vo.setAction(entity.getAction());
        vo.setFromStatus(entity.getFromStatus());
        vo.setToStatus(entity.getToStatus());
        vo.setOperatorUserId(entity.getOperatorUserId());
        vo.setOperatorName(entity.getOperatorName());
        vo.setOperatorAccountType(entity.getOperatorAccountType());
        vo.setRemark(entity.getRemark());
        vo.setCreatedAt(entity.getCreatedAt());
        return vo;
    }
}
