package org.example.service;

import org.example.dto.FinanceRecordVO;
import org.example.dto.PageResult;
import org.example.entity.FinanceRecordEntity;
import org.example.entity.TicketEntity;
import org.example.repository.FinanceRecordRepository;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FinanceService {

    public static final String STATUS_PENDING = "待打款";
    public static final String STATUS_SUCCESS = "打款成功";
    public static final String TYPE_PAY = "打款";

    private final FinanceRecordRepository financeRecordRepository;
    private final TicketService ticketService;

    public FinanceService(FinanceRecordRepository financeRecordRepository,
                          @Lazy TicketService ticketService) {
        this.financeRecordRepository = financeRecordRepository;
        this.ticketService = ticketService;
    }

    @Transactional(readOnly = true)
    public PageResult<FinanceRecordVO> list(String orderId, String financeStatus, String ticketNo,
                                            int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        final Long tenantId = UserContext.getCurrentTenantId();

        Specification<FinanceRecordEntity> spec = new Specification<FinanceRecordEntity>() {
            @Override
            public Predicate toPredicate(javax.persistence.criteria.Root<FinanceRecordEntity> root,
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
                if (StringUtils.hasText(financeStatus)) {
                    predicates.add(cb.equal(root.get("financeStatus"), financeStatus.trim()));
                }
                if (StringUtils.hasText(ticketNo)) {
                    predicates.add(cb.like(root.get("ticketNo"), "%" + ticketNo.trim() + "%"));
                }
                return cb.and(predicates.toArray(new Predicate[0]));
            }
        };

        Page<FinanceRecordEntity> result = financeRecordRepository.findAll(spec, pageable);
        List<FinanceRecordVO> list = new ArrayList<FinanceRecordVO>();
        for (FinanceRecordEntity entity : result.getContent()) {
            list.add(toVO(entity));
        }
        return new PageResult<FinanceRecordVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public FinanceRecordEntity createPendingFromTicket(TicketEntity ticket) {
        FinanceRecordEntity existing = financeRecordRepository.findByTicketId(ticket.getTicketId()).orElse(null);
        if (existing != null) {
            return existing;
        }
        UserContext.LoginUser current = UserContext.getCurrentUser();
        FinanceRecordEntity entity = new FinanceRecordEntity();
        entity.setTenantId(ticket.getTenantId());
        entity.setTicketId(ticket.getTicketId());
        entity.setTicketNo(ticket.getTicketNo());
        entity.setOrderId(ticket.getOrderId());
        entity.setRecordType(TYPE_PAY);
        entity.setAmount(ticket.getAmount() == null ? BigDecimal.ZERO : ticket.getAmount());
        entity.setFinanceStatus(STATUS_PENDING);
        entity.setOperatorUserId(current.getUserId());
        entity.setOperatorName(current.getDisplayName());
        entity.setRemark(ticket.getReason());
        return financeRecordRepository.save(entity);
    }

    @Transactional
    public FinanceRecordVO confirmPay(Long financeId) {
        FinanceRecordEntity entity = financeRecordRepository.findById(financeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "财务记录不存在"));
        if (!UserContext.getCurrentTenantId().equals(entity.getTenantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他租户的财务记录");
        }
        if (STATUS_SUCCESS.equals(entity.getFinanceStatus())) {
            return toVO(entity);
        }
        if (!STATUS_PENDING.equals(entity.getFinanceStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前状态不可打款");
        }
        UserContext.LoginUser current = UserContext.getCurrentUser();
        entity.setFinanceStatus(STATUS_SUCCESS);
        entity.setPaidAt(LocalDateTime.now());
        entity.setOperatorUserId(current.getUserId());
        entity.setOperatorName(current.getDisplayName());
        FinanceRecordEntity saved = financeRecordRepository.save(entity);
        ticketService.completeByExternal(saved.getTicketId(), "财务打款成功");
        return toVO(saved);
    }

    private FinanceRecordVO toVO(FinanceRecordEntity entity) {
        FinanceRecordVO vo = new FinanceRecordVO();
        vo.setFinanceId(entity.getFinanceId());
        vo.setTenantId(entity.getTenantId());
        vo.setTicketId(entity.getTicketId());
        vo.setTicketNo(entity.getTicketNo());
        vo.setOrderId(entity.getOrderId());
        vo.setRecordType(entity.getRecordType());
        vo.setAmount(entity.getAmount());
        vo.setFinanceStatus(entity.getFinanceStatus());
        vo.setPaidAt(entity.getPaidAt());
        vo.setOperatorName(entity.getOperatorName());
        vo.setRemark(entity.getRemark());
        vo.setCreatedAt(entity.getCreatedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        return vo;
    }
}
