package org.example.service;

import org.example.dto.LogisticsShipmentVO;
import org.example.dto.PageResult;
import org.example.entity.LogisticsShipmentEntity;
import org.example.entity.TicketEntity;
import org.example.repository.LogisticsShipmentRepository;
import org.example.security.UserContext;
import org.springframework.context.annotation.Lazy;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class LogisticsService {

    public static final String STATUS_PENDING = "待发货";
    public static final String STATUS_SUCCESS = "发货成功";
    public static final String TYPE_RESHIP = "补发";

    private final LogisticsShipmentRepository logisticsShipmentRepository;
    private final TicketService ticketService;

    public LogisticsService(LogisticsShipmentRepository logisticsShipmentRepository,
                            @Lazy TicketService ticketService) {
        this.logisticsShipmentRepository = logisticsShipmentRepository;
        this.ticketService = ticketService;
    }

    @Transactional(readOnly = true)
    public PageResult<LogisticsShipmentVO> list(String orderId, String shipmentStatus, String ticketNo,
                                                int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        final Long tenantId = UserContext.getCurrentTenantId();

        Specification<LogisticsShipmentEntity> spec = new Specification<LogisticsShipmentEntity>() {
            @Override
            public Predicate toPredicate(javax.persistence.criteria.Root<LogisticsShipmentEntity> root,
                                         javax.persistence.criteria.CriteriaQuery<?> query,
                                         javax.persistence.criteria.CriteriaBuilder cb) {
                List<Predicate> predicates = new ArrayList<Predicate>();
                predicates.add(cb.equal(root.get("tenantId"), tenantId));
                if (StringUtils.hasText(orderId)) {
                    try {
                        predicates.add(cb.equal(root.get("orderId"), Long.valueOf(orderId.trim())));
                    } catch (NumberFormatException ex) {
                        predicates.add(cb.disjunction());
                    }
                }
                if (StringUtils.hasText(shipmentStatus)) {
                    predicates.add(cb.equal(root.get("shipmentStatus"), shipmentStatus.trim()));
                }
                if (StringUtils.hasText(ticketNo)) {
                    predicates.add(cb.like(root.get("ticketNo"), "%" + ticketNo.trim() + "%"));
                }
                return cb.and(predicates.toArray(new Predicate[0]));
            }
        };

        Page<LogisticsShipmentEntity> result = logisticsShipmentRepository.findAll(spec, pageable);
        List<LogisticsShipmentVO> list = new ArrayList<LogisticsShipmentVO>();
        for (LogisticsShipmentEntity entity : result.getContent()) {
            list.add(toVO(entity));
        }
        return new PageResult<LogisticsShipmentVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public LogisticsShipmentEntity createPendingFromTicket(TicketEntity ticket) {
        LogisticsShipmentEntity existing = logisticsShipmentRepository.findByTicketId(ticket.getTicketId()).orElse(null);
        if (existing != null) {
            return existing;
        }
        UserContext.LoginUser current = UserContext.getCurrentUser();
        LogisticsShipmentEntity entity = new LogisticsShipmentEntity();
        entity.setTenantId(ticket.getTenantId());
        entity.setTicketId(ticket.getTicketId());
        entity.setTicketNo(ticket.getTicketNo());
        entity.setOrderId(ticket.getOrderId());
        entity.setRecordType(TYPE_RESHIP);
        entity.setShipmentStatus(STATUS_PENDING);
        entity.setOperatorUserId(current.getUserId());
        entity.setOperatorName(current.getDisplayName());
        entity.setRemark(ticket.getReason());
        return logisticsShipmentRepository.save(entity);
    }

    @Transactional
    public LogisticsShipmentVO confirmShip(Long shipmentId) {
        LogisticsShipmentEntity entity = logisticsShipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "发货记录不存在"));
        if (!UserContext.getCurrentTenantId().equals(entity.getTenantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他租户的发货记录");
        }
        if (STATUS_SUCCESS.equals(entity.getShipmentStatus())) {
            return toVO(entity);
        }
        if (!STATUS_PENDING.equals(entity.getShipmentStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前状态不可发货");
        }
        UserContext.LoginUser current = UserContext.getCurrentUser();
        entity.setShipmentStatus(STATUS_SUCCESS);
        entity.setShippedAt(LocalDateTime.now());
        entity.setOperatorUserId(current.getUserId());
        entity.setOperatorName(current.getDisplayName());
        LogisticsShipmentEntity saved = logisticsShipmentRepository.save(entity);
        ticketService.completeByExternal(saved.getTicketId(), "物流发货成功");
        return toVO(saved);
    }

    private LogisticsShipmentVO toVO(LogisticsShipmentEntity entity) {
        LogisticsShipmentVO vo = new LogisticsShipmentVO();
        vo.setShipmentId(entity.getShipmentId());
        vo.setTenantId(entity.getTenantId());
        vo.setTicketId(entity.getTicketId());
        vo.setTicketNo(entity.getTicketNo());
        vo.setOrderId(entity.getOrderId());
        vo.setRecordType(entity.getRecordType());
        vo.setShipmentStatus(entity.getShipmentStatus());
        vo.setShippedAt(entity.getShippedAt());
        vo.setOperatorName(entity.getOperatorName());
        vo.setRemark(entity.getRemark());
        vo.setCreatedAt(entity.getCreatedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        return vo;
    }
}
