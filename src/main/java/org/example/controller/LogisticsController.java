package org.example.controller;

import org.example.dto.LogisticsShipmentVO;
import org.example.dto.PageResult;
import org.example.service.LogisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logistics")
public class LogisticsController {

    private final LogisticsService logisticsService;

    public LogisticsController(LogisticsService logisticsService) {
        this.logisticsService = logisticsService;
    }

    @GetMapping
    public PageResult<LogisticsShipmentVO> list(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String shipmentStatus,
            @RequestParam(required = false) String ticketNo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return logisticsService.list(orderId, shipmentStatus, ticketNo, page, size);
    }

    @PostMapping("/{shipmentId}/ship")
    public LogisticsShipmentVO ship(@PathVariable Long shipmentId) {
        return logisticsService.confirmShip(shipmentId);
    }
}
