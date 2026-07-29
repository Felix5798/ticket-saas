package org.example.service;

import org.example.dto.CreateTicketItemRequest;
import org.example.dto.CreateTicketRequest;
import org.example.dto.PageResult;
import org.example.dto.TicketActionRequest;
import org.example.dto.TicketApprovalLogVO;
import org.example.dto.TicketItemVO;
import org.example.dto.TicketVO;
import org.example.entity.OrderEntity;
import org.example.entity.OrderItemEntity;
import org.example.entity.TicketApprovalLogEntity;
import org.example.entity.TicketEntity;
import org.example.entity.TicketItemEntity;
import org.example.repository.OrderItemRepository;
import org.example.repository.OrderRepository;
import org.example.repository.TicketApprovalLogRepository;
import org.example.repository.TicketItemRepository;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TicketService {

    public static final String STATUS_CREATED = "已创建";
    public static final String STATUS_APPROVING = "审批中";
    public static final String STATUS_APPROVED = "审批完毕";
    public static final String STATUS_OPERATING = "操作中";
    public static final String STATUS_DONE = "操作完毕";

    public static final String ORDER_PENDING_PAY = "待付款";
    public static final String ORDER_PENDING_SHIP = "待发货";
    public static final String ORDER_SHIPPED = "已发货";
    public static final String ORDER_SIGNED = "已签收";
    public static final String ORDER_FINISHED = "已完结";
    public static final String ORDER_AFTERSALE = "售后中";

    private static final Set<String> ALLOWED_TYPES = new HashSet<String>(
            Arrays.asList("打款", "瑕疵", "补发")
    );

    private final TicketRepository ticketRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final TicketItemRepository ticketItemRepository;
    private final TicketApprovalLogRepository approvalLogRepository;
    private final FinanceService financeService;
    private final LogisticsService logisticsService;
    private final ApprovalSettingsService approvalSettingsService;

    public TicketService(TicketRepository ticketRepository,
                         OrderRepository orderRepository,
                         OrderItemRepository orderItemRepository,
                         TicketItemRepository ticketItemRepository,
                         TicketApprovalLogRepository approvalLogRepository,
                         FinanceService financeService,
                         LogisticsService logisticsService,
                         ApprovalSettingsService approvalSettingsService) {
        this.ticketRepository = ticketRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.ticketItemRepository = ticketItemRepository;
        this.approvalLogRepository = approvalLogRepository;
        this.financeService = financeService;
        this.logisticsService = logisticsService;
        this.approvalSettingsService = approvalSettingsService;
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

        List<Long> ticketIds = new ArrayList<Long>();
        for (TicketEntity entity : result.getContent()) {
            ticketIds.add(entity.getTicketId());
        }
        Map<Long, List<TicketItemVO>> itemsMap = loadTicketItemsMap(ticketIds);
        org.example.entity.TenantApprovalSettingsEntity settings =
                approvalSettingsService.getSettingsForTenant(current.getTenantId());

        List<TicketVO> list = new ArrayList<TicketVO>();
        for (TicketEntity entity : result.getContent()) {
            TicketVO vo = toVO(entity);
            List<TicketItemVO> items = itemsMap.get(entity.getTicketId());
            attachItems(vo, items != null ? items : new ArrayList<TicketItemVO>());
            fillCanApprove(vo, settings);
            list.add(vo);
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "工单类型无效，可选：打款/瑕疵/补发");
        }

        UserContext.LoginUser current = UserContext.getCurrentUser();
        Long tenantId = current.getTenantId();
        OrderEntity order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));
        if (!tenantId.equals(order.getMerchantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他租户的订单");
        }
        validateTicketCreatable(order, request.getTicketType());

        TicketEntity entity = new TicketEntity();
        entity.setTicketNo(generateTicketNo());
        entity.setTenantId(tenantId);
        entity.setCreatorUserId(current.getUserId());
        entity.setCreatorName(current.getDisplayName());
        entity.setOrderId(order.getOrderId());
        entity.setOrderItemId(null);
        entity.setTicketType(request.getTicketType());
        entity.setTicketStatus(STATUS_CREATED);
        entity.setReason(request.getReason());
        entity.setRemark(request.getRemark());
        entity.setHandlerName(current.getDisplayName());
        entity.setMerchantId(order.getMerchantId());
        entity.setMerchantName(order.getMerchantName());
        entity.setShopId(order.getShopId());
        entity.setShopName(order.getShopName());
        entity.setPlatformId(order.getPlatformId());
        entity.setPlatformName(order.getPlatformName());
        entity.setBuyerName(order.getBuyerName());

        List<SelectedTicketItem> selectedItems = resolveSelectedItems(request, order.getOrderId());
        if (!selectedItems.isEmpty()) {
            entity.setOrderItemId(selectedItems.get(0).orderItem.getOrderItemId());
        }

        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (SelectedTicketItem selected : selectedItems) {
            itemsTotal = itemsTotal.add(selected.lineAmount());
        }
        if ("打款".equals(request.getTicketType())
                && (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0)
                && itemsTotal.compareTo(BigDecimal.ZERO) > 0) {
            entity.setAmount(itemsTotal);
        } else {
            entity.setAmount(request.getAmount());
        }

        TicketEntity saved = ticketRepository.save(entity);
        List<TicketItemVO> itemVOs = new ArrayList<TicketItemVO>();
        for (SelectedTicketItem selected : selectedItems) {
            OrderItemEntity item = selected.orderItem;
            TicketItemEntity link = new TicketItemEntity();
            link.setTicketId(saved.getTicketId());
            link.setOrderItemId(item.getOrderItemId());
            link.setSkuId(item.getSkuId());
            link.setSkuName(item.getSkuName());
            link.setParentId(item.getParentId());
            link.setParentName(item.getParentName());
            link.setQuantity(selected.quantity);
            link.setUnitPrice(item.getUnitPrice() == null ? BigDecimal.ZERO : item.getUnitPrice());
            link.setAmount(selected.lineAmount());
            TicketItemEntity savedItem = ticketItemRepository.save(link);
            itemVOs.add(toItemVO(savedItem));
        }

        TicketActionRequest createLogReq = new TicketActionRequest();
        createLogReq.setRemark(request.getRemark());
        writeLog(saved, "创建工单", null, STATUS_CREATED, createLogReq);

        applyOrderStatusOnTicketCreate(order);

        TicketVO vo = toVO(saved);
        attachItems(vo, itemVOs);
        return vo;
    }

    private void validateTicketCreatable(OrderEntity order, String ticketType) {
        String status = order.getOrderStatus();
        if (ORDER_PENDING_PAY.equals(status) || ORDER_PENDING_SHIP.equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "订单状态「" + status + "」不可创建工单");
        }
        if (ORDER_SHIPPED.equals(status)) {
            if (!"补发".equals(ticketType)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "已发货订单仅可创建补发工单");
            }
            return;
        }
        if (ORDER_SIGNED.equals(status) || ORDER_FINISHED.equals(status) || ORDER_AFTERSALE.equals(status)) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "订单状态「" + status + "」不可创建工单");
    }

    private void applyOrderStatusOnTicketCreate(OrderEntity order) {
        String status = order.getOrderStatus();
        // 已发货开补发：订单状态不变
        if (ORDER_SHIPPED.equals(status)) {
            return;
        }
        // 已签收/已完结开单：进入售后中，并记录原状态
        if (ORDER_SIGNED.equals(status) || ORDER_FINISHED.equals(status)) {
            order.setPreAftersaleStatus(status);
            order.setOrderStatus(ORDER_AFTERSALE);
            orderRepository.save(order);
            return;
        }
        // 售后中：保持不变
    }

    /**
     * 该订单下无进行中工单时，从售后中恢复到进入售前状态。
     */
    private void restoreOrderIfNoOpenTickets(Long orderId) {
        if (orderId == null) {
            return;
        }
        long openCount = ticketRepository.countByOrderIdAndTicketStatusNot(orderId, STATUS_DONE);
        if (openCount > 0) {
            return;
        }
        OrderEntity order = orderRepository.findById(orderId).orElse(null);
        if (order == null || !ORDER_AFTERSALE.equals(order.getOrderStatus())) {
            return;
        }
        String restore = order.getPreAftersaleStatus();
        if (!StringUtils.hasText(restore)) {
            restore = ORDER_SIGNED;
        }
        order.setOrderStatus(restore);
        order.setPreAftersaleStatus(null);
        orderRepository.save(order);
    }

    private void attachItems(TicketVO vo, List<TicketItemVO> items) {
        List<TicketItemVO> safeItems = items != null ? items : new ArrayList<TicketItemVO>();
        vo.setItems(safeItems);
        BigDecimal skuAmount = BigDecimal.ZERO;
        for (TicketItemVO item : safeItems) {
            if (item.getAmount() != null) {
                skuAmount = skuAmount.add(item.getAmount());
            } else if (item.getUnitPrice() != null && item.getQuantity() != null) {
                skuAmount = skuAmount.add(
                        item.getUnitPrice()
                                .multiply(BigDecimal.valueOf(item.getQuantity()))
                                .setScale(2, RoundingMode.HALF_UP));
            }
        }
        vo.setSkuAmount(skuAmount);
    }

    private static class SelectedTicketItem {
        private final OrderItemEntity orderItem;
        private final int quantity;

        private SelectedTicketItem(OrderItemEntity orderItem, int quantity) {
            this.orderItem = orderItem;
            this.quantity = quantity;
        }

        private BigDecimal lineAmount() {
            BigDecimal unit = orderItem.getUnitPrice() == null ? BigDecimal.ZERO : orderItem.getUnitPrice();
            return unit.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        }
    }

    private List<SelectedTicketItem> resolveSelectedItems(CreateTicketRequest request, Long orderId) {
        Map<Long, OrderItemEntity> byId = new HashMap<Long, OrderItemEntity>();
        for (OrderItemEntity item : orderItemRepository.findByOrderIdIn(Collections.singletonList(orderId))) {
            byId.put(item.getOrderItemId(), item);
        }

        List<SelectedTicketItem> result = new ArrayList<SelectedTicketItem>();
        LinkedHashSet<Long> seen = new LinkedHashSet<Long>();

        if (request.getItems() != null) {
            for (CreateTicketItemRequest reqItem : request.getItems()) {
                if (reqItem == null || reqItem.getOrderItemId() == null) {
                    continue;
                }
                Long id = reqItem.getOrderItemId();
                if (!seen.add(id)) {
                    continue;
                }
                OrderItemEntity item = byId.get(id);
                if (item == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "关联明细不属于该订单：" + id);
                }
                int maxQty = item.getQuantity() == null ? 0 : item.getQuantity();
                if (maxQty < 1) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单明细数量无效：" + id);
                }
                Integer qty = reqItem.getQuantity();
                if (qty == null) {
                    qty = maxQty;
                }
                if (qty < 1 || qty > maxQty) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "SKU「" + item.getSkuName() + "」数量需在 1~" + maxQty + " 之间");
                }
                result.add(new SelectedTicketItem(item, qty));
            }
        }

        if (result.isEmpty()) {
            List<Long> legacyIds = resolveOrderItemIds(request);
            for (Long id : legacyIds) {
                OrderItemEntity item = byId.get(id);
                if (item == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "关联明细不属于该订单：" + id);
                }
                result.add(new SelectedTicketItem(item, item.getQuantity()));
            }
        }
        return result;
    }

    private List<Long> resolveOrderItemIds(CreateTicketRequest request) {
        LinkedHashSet<Long> ids = new LinkedHashSet<Long>();
        if (request.getOrderItemIds() != null) {
            for (Long id : request.getOrderItemIds()) {
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        if (ids.isEmpty() && request.getOrderItemId() != null) {
            ids.add(request.getOrderItemId());
        }
        return new ArrayList<Long>(ids);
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
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVING, "仅「审批中」工单可通过审批");
        requireCanApprove(ticket);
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
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVING, "仅「审批中」工单可驳回");
        requireCanApprove(ticket);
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
        if (!"瑕疵".equals(ticket.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅瑕疵工单可手动开始操作，打款请发起打款，补发请发起发货");
        }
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
        if (!"瑕疵".equals(ticket.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅瑕疵工单可手动操作完毕");
        }
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_DONE);
        appendRemark(ticket, request, "操作完毕");
        TicketEntity saved = ticketRepository.save(ticket);
        writeLog(saved, "操作完毕", from, STATUS_DONE, request);
        restoreOrderIfNoOpenTickets(saved.getOrderId());
        return toVO(saved);
    }

    @Transactional
    public TicketVO startPayment(Long ticketId, TicketActionRequest request) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVED, "仅「审批完毕」工单可发起打款");
        if (!"打款".equals(ticket.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅打款工单可发起打款");
        }
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_OPERATING);
        ticket.setHandlerName(UserContext.getCurrentUser().getDisplayName());
        appendRemark(ticket, request, "发起打款");
        TicketEntity saved = ticketRepository.save(ticket);
        financeService.createPendingFromTicket(saved);
        writeLog(saved, "发起打款", from, STATUS_OPERATING, request);
        return toVO(saved);
    }

    @Transactional
    public TicketVO startShipment(Long ticketId, TicketActionRequest request) {
        TicketEntity ticket = getAccessibleTicket(ticketId);
        assertStatus(ticket, STATUS_APPROVED, "仅「审批完毕」工单可发起发货");
        if (!"补发".equals(ticket.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅补发工单可发起发货");
        }
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_OPERATING);
        ticket.setHandlerName(UserContext.getCurrentUser().getDisplayName());
        appendRemark(ticket, request, "发起发货");
        TicketEntity saved = ticketRepository.save(ticket);
        logisticsService.createPendingFromTicket(saved);
        writeLog(saved, "发起发货", from, STATUS_OPERATING, request);
        return toVO(saved);
    }

    /**
     * 财务打款成功 / 物流发货成功后回写工单为操作完毕。
     */
    @Transactional
    public void completeByExternal(Long ticketId, String actionRemark) {
        TicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "工单不存在"));
        if (STATUS_DONE.equals(ticket.getTicketStatus())) {
            return;
        }
        if (!STATUS_OPERATING.equals(ticket.getTicketStatus()) && !STATUS_APPROVED.equals(ticket.getTicketStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "工单当前状态不可完结：" + ticket.getTicketStatus());
        }
        String from = ticket.getTicketStatus();
        ticket.setTicketStatus(STATUS_DONE);
        if (StringUtils.hasText(actionRemark)) {
            String old = ticket.getRemark();
            ticket.setRemark(StringUtils.hasText(old) ? old + "；" + actionRemark : actionRemark);
        }
        TicketEntity saved = ticketRepository.save(ticket);
        TicketActionRequest logReq = new TicketActionRequest();
        logReq.setRemark(actionRemark);
        writeLog(saved, "工单完结", from, STATUS_DONE, logReq);
        restoreOrderIfNoOpenTickets(saved.getOrderId());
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

    private void requireCanApprove(TicketEntity ticket) {
        BigDecimal skuAmount = sumTicketSkuAmount(ticket.getTicketId());
        BigDecimal paymentAmount = ticket.getAmount() != null ? ticket.getAmount() : BigDecimal.ZERO;
        org.example.entity.TenantApprovalSettingsEntity settings =
                approvalSettingsService.getSettingsForTenant(ticket.getTenantId());
        if (!approvalSettingsService.canCurrentUserApprove(
                ticket.getTicketType(), skuAmount, paymentAmount, settings)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "当前账号无权审批该工单，请由主账号处理或检查金额阈值设置");
        }
    }

    private void fillCanApprove(TicketVO vo, org.example.entity.TenantApprovalSettingsEntity settings) {
        if (!STATUS_APPROVING.equals(vo.getTicketStatus())) {
            vo.setCanApprove(false);
            return;
        }
        BigDecimal skuAmount = vo.getSkuAmount() != null ? vo.getSkuAmount() : BigDecimal.ZERO;
        BigDecimal paymentAmount = vo.getAmount() != null ? vo.getAmount() : BigDecimal.ZERO;
        vo.setCanApprove(approvalSettingsService.canCurrentUserApprove(
                vo.getTicketType(), skuAmount, paymentAmount, settings));
    }

    private BigDecimal sumTicketSkuAmount(Long ticketId) {
        List<TicketItemEntity> items = ticketItemRepository.findByTicketIdInOrderByTicketItemIdAsc(
                Collections.singletonList(ticketId));
        BigDecimal sum = BigDecimal.ZERO;
        for (TicketItemEntity item : items) {
            if (item.getAmount() != null) {
                sum = sum.add(item.getAmount());
            } else if (item.getUnitPrice() != null && item.getQuantity() != null) {
                sum = sum.add(item.getUnitPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity()))
                        .setScale(2, RoundingMode.HALF_UP));
            }
        }
        return sum;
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

    private Map<Long, List<TicketItemVO>> loadTicketItemsMap(List<Long> ticketIds) {
        Map<Long, List<TicketItemVO>> map = new HashMap<Long, List<TicketItemVO>>();
        if (ticketIds == null || ticketIds.isEmpty()) {
            return map;
        }
        List<TicketItemEntity> rows = ticketItemRepository.findByTicketIdInOrderByTicketItemIdAsc(ticketIds);
        for (TicketItemEntity row : rows) {
            List<TicketItemVO> bucket = map.get(row.getTicketId());
            if (bucket == null) {
                bucket = new ArrayList<TicketItemVO>();
                map.put(row.getTicketId(), bucket);
            }
            bucket.add(toItemVO(row));
        }
        return map;
    }

    private TicketItemVO toItemVO(TicketItemEntity entity) {
        TicketItemVO vo = new TicketItemVO();
        vo.setTicketItemId(entity.getTicketItemId());
        vo.setOrderItemId(entity.getOrderItemId());
        vo.setSkuId(entity.getSkuId());
        vo.setSkuName(entity.getSkuName());
        vo.setParentId(entity.getParentId());
        vo.setParentName(entity.getParentName());
        vo.setQuantity(entity.getQuantity());
        vo.setUnitPrice(entity.getUnitPrice());
        vo.setAmount(entity.getAmount());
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
