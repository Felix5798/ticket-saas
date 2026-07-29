package org.example.service;

import org.example.dto.CreateTicketRequest;
import org.example.dto.PageResult;
import org.example.dto.TicketVO;
import org.example.entity.OrderEntity;
import org.example.entity.TicketEntity;
import org.example.repository.OrderRepository;
import org.example.repository.TicketRepository;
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

    private static final Set<String> ALLOWED_TYPES = new HashSet<String>(
            Arrays.asList("打款", "瑕疵", "补发", "退货")
    );

    private final TicketRepository ticketRepository;
    private final OrderRepository orderRepository;

    public TicketService(TicketRepository ticketRepository, OrderRepository orderRepository) {
        this.ticketRepository = ticketRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<TicketVO> listTickets(String ticketNo, String orderId, String ticketStatus,
                                            String platformName, String shopName, int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<TicketEntity> spec = buildSpec(ticketNo, orderId, ticketStatus, platformName, shopName);
        Page<TicketEntity> result = ticketRepository.findAll(spec, pageable);

        List<TicketVO> list = new ArrayList<TicketVO>();
        for (TicketEntity entity : result.getContent()) {
            list.add(toVO(entity));
        }
        return new PageResult<TicketVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public TicketVO createTicket(CreateTicketRequest request) {
        if (request.getOrderId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单ID不能为空");
        }
        if (!StringUtils.hasText(request.getTicketType()) || !ALLOWED_TYPES.contains(request.getTicketType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "工单类型无效，可选：打款/瑕疵/补发/退货");
        }

        OrderEntity order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));

        TicketEntity entity = new TicketEntity();
        entity.setTicketNo(generateTicketNo());
        entity.setOrderId(order.getOrderId());
        entity.setOrderItemId(request.getOrderItemId());
        entity.setTicketType(request.getTicketType());
        entity.setTicketStatus("待处理");
        entity.setReason(request.getReason());
        entity.setRemark(request.getRemark());
        entity.setAmount(request.getAmount());
        entity.setHandlerName(request.getHandlerName());
        entity.setMerchantId(order.getMerchantId());
        entity.setMerchantName(order.getMerchantName());
        entity.setShopId(order.getShopId());
        entity.setShopName(order.getShopName());
        entity.setPlatformId(order.getPlatformId());
        entity.setPlatformName(order.getPlatformName());
        entity.setBuyerName(order.getBuyerName());

        TicketEntity saved = ticketRepository.save(entity);
        return toVO(saved);
    }

    private Specification<TicketEntity> buildSpec(final String ticketNo, final String orderId,
                                                  final String ticketStatus, final String platformName,
                                                  final String shopName) {
        return new Specification<TicketEntity>() {
            @Override
            public Predicate toPredicate(javax.persistence.criteria.Root<TicketEntity> root,
                                         javax.persistence.criteria.CriteriaQuery<?> query,
                                         javax.persistence.criteria.CriteriaBuilder cb) {
                List<Predicate> predicates = new ArrayList<Predicate>();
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
        vo.setCreatedAt(entity.getCreatedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        return vo;
    }
}
