package org.example.controller;

import org.example.dto.OrderVO;
import org.example.dto.PageResult;
import org.example.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<String, String>();
        result.put("status", "ok");
        return result;
    }

    @GetMapping("/orders")
    public PageResult<OrderVO> listOrders(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String platformName,
            @RequestParam(required = false) String shopName,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return orderService.listOrders(orderId, orderStatus, platformName, shopName, page, size);
    }

    @GetMapping("/orders/{orderId}")
    public OrderVO getOrder(@PathVariable Long orderId) {
        return orderService.getOrder(orderId);
    }
}
