package org.example.service;

import org.example.dto.OrderItemVO;
import org.example.dto.OrderVO;
import org.example.dto.PageResult;
import org.example.entity.OrderEntity;
import org.example.entity.OrderItemEntity;
import org.example.repository.OrderItemRepository;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<OrderVO> listOrders(String orderId, String orderStatus, String platformName,
                                          String shopName, int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "orderedAt"));

        // 轻量分页 + 单独查明细，避免 JOIN FETCH 在远端链路上更容易超时/断连
        Specification<OrderEntity> spec = buildSpec(
                UserContext.getCurrentTenantId(), orderId, orderStatus, platformName, shopName);
        Page<OrderEntity> result = orderRepository.findAll(spec, pageable);

        List<Long> ids = new ArrayList<Long>();
        for (OrderEntity entity : result.getContent()) {
            ids.add(entity.getOrderId());
        }

        Map<Long, List<OrderItemEntity>> itemsByOrderId = new HashMap<Long, List<OrderItemEntity>>();
        if (!ids.isEmpty()) {
            List<OrderItemEntity> items = orderItemRepository.findByOrderIdIn(ids);
            for (OrderItemEntity item : items) {
                List<OrderItemEntity> bucket = itemsByOrderId.get(item.getOrderId());
                if (bucket == null) {
                    bucket = new ArrayList<OrderItemEntity>();
                    itemsByOrderId.put(item.getOrderId(), bucket);
                }
                bucket.add(item);
            }
        }

        List<OrderVO> list = new ArrayList<OrderVO>();
        for (OrderEntity entity : result.getContent()) {
            List<OrderItemEntity> items = itemsByOrderId.get(entity.getOrderId());
            list.add(toVO(entity, items != null ? items : new ArrayList<OrderItemEntity>()));
        }
        return new PageResult<OrderVO>(list, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public OrderVO getOrder(Long orderId) {
        OrderEntity entity = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在"));
        if (!UserContext.getCurrentTenantId().equals(entity.getMerchantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权查看其他租户的订单");
        }
        List<OrderItemEntity> items = orderItemRepository.findByOrderIdIn(Collections.singletonList(orderId));
        return toVO(entity, items);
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

    private OrderVO toVO(OrderEntity entity, List<OrderItemEntity> itemEntities) {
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
        vo.setPreAftersaleStatus(entity.getPreAftersaleStatus());
        vo.setReason(entity.getReason());
        vo.setRemark(entity.getRemark());
        vo.setShippingFee(entity.getShippingFee());

        List<OrderItemVO> items = new ArrayList<OrderItemVO>();
        if (itemEntities != null) {
            for (OrderItemEntity item : itemEntities) {
                OrderItemVO itemVO = new OrderItemVO();
                itemVO.setOrderItemId(item.getOrderItemId());
                itemVO.setOrderId(item.getOrderId());
                itemVO.setSkuId(item.getSkuId());
                itemVO.setSkuName(item.getSkuName());
                itemVO.setParentId(item.getParentId());
                itemVO.setParentName(item.getParentName());
                itemVO.setQuantity(item.getQuantity());
                itemVO.setUnitPrice(item.getUnitPrice());
                items.add(itemVO);
            }
        }
        vo.setItems(items);
        return vo;
    }
}
