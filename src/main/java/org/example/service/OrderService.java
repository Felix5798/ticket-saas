package org.example.service;

import org.example.dto.OrderItemVO;
import org.example.dto.OrderVO;
import org.example.dto.PageResult;
import org.example.entity.OrderEntity;
import org.example.entity.OrderItemEntity;
import org.example.repository.OrderRepository;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<OrderVO> listOrders(String orderId, String orderStatus, String platformName,
                                          String shopName, int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "orderedAt"));

        Specification<OrderEntity> spec = buildSpec(
                UserContext.getCurrentTenantId(), orderId, orderStatus, platformName, shopName);
        Page<OrderEntity> result = orderRepository.findAll(spec, pageable);

        List<Long> ids = new ArrayList<Long>();
        for (OrderEntity entity : result.getContent()) {
            ids.add(entity.getOrderId());
        }

        Map<Long, OrderEntity> withItemsMap = new HashMap<Long, OrderEntity>();
        if (!ids.isEmpty()) {
            List<OrderEntity> withItems = orderRepository.findByOrderIdInWithItems(ids);
            for (OrderEntity entity : withItems) {
                withItemsMap.put(entity.getOrderId(), entity);
            }
        }

        List<OrderVO> list = new ArrayList<OrderVO>();
        for (OrderEntity entity : result.getContent()) {
            OrderEntity full = withItemsMap.get(entity.getOrderId());
            list.add(toVO(full != null ? full : entity));
        }
        return new PageResult<OrderVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public OrderVO getOrder(Long orderId) {
        OrderEntity entity = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));
        if (!UserContext.getCurrentTenantId().equals(entity.getMerchantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权查看其他租户的订单");
        }
        return toVO(entity);
    }

    private Specification<OrderEntity> buildSpec(final Long tenantId, final String orderId, final String orderStatus,
                                                 final String platformName, final String shopName) {
        return new Specification<OrderEntity>() {
            @Override
            public Predicate toPredicate(javax.persistence.criteria.Root<OrderEntity> root,
                                         javax.persistence.criteria.CriteriaQuery<?> query,
                                         javax.persistence.criteria.CriteriaBuilder cb) {
                List<Predicate> predicates = new ArrayList<Predicate>();
                // 当前数据模型中 merchant_id 对应租户（卖家公司）
                predicates.add(cb.equal(root.get("merchantId"), tenantId));
                if (StringUtils.hasText(orderId)) {
                    String keyword = orderId.trim();
                    try {
                        predicates.add(cb.equal(root.get("orderId"), Long.valueOf(keyword)));
                    } catch (NumberFormatException ex) {
                        predicates.add(cb.disjunction());
                    }
                }
                if (StringUtils.hasText(orderStatus)) {
                    predicates.add(cb.equal(root.get("orderStatus"), orderStatus.trim()));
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

    private OrderVO toVO(OrderEntity entity) {
        OrderVO vo = new OrderVO();
        vo.setOrderId(entity.getOrderId());
        vo.setAmount(entity.getAmount());
        vo.setBuyerName(entity.getBuyerName());
        vo.setBuyerMobile(entity.getBuyerMobile());
        vo.setBuyerAddress(entity.getBuyerAddress());
        vo.setMerchantId(entity.getMerchantId());
        vo.setMerchantName(entity.getMerchantName());
        vo.setShopId(entity.getShopId());
        vo.setShopName(entity.getShopName());
        vo.setPlatformId(entity.getPlatformId());
        vo.setPlatformName(entity.getPlatformName());
        vo.setOrderedAt(entity.getOrderedAt());
        vo.setOrderStatus(entity.getOrderStatus());
        vo.setReason(entity.getReason());
        vo.setRemark(entity.getRemark());
        vo.setShippingFee(entity.getShippingFee());

        List<OrderItemVO> items = new ArrayList<OrderItemVO>();
        if (entity.getItems() != null) {
            for (OrderItemEntity item : entity.getItems()) {
                OrderItemVO itemVO = new OrderItemVO();
                itemVO.setOrderItemId(item.getOrderItemId());
                itemVO.setOrderId(item.getOrderId());
                itemVO.setSkuId(item.getSkuId());
                itemVO.setSkuName(item.getSkuName());
                itemVO.setQuantity(item.getQuantity());
                itemVO.setUnitPrice(item.getUnitPrice());
                items.add(itemVO);
            }
        }
        vo.setItems(items);
        return vo;
    }
}
