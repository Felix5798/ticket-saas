package org.example.controller;

import org.example.dto.FinanceRecordVO;
import org.example.dto.PageResult;
import org.example.service.FinanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @GetMapping
    public PageResult<FinanceRecordVO> list(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String financeStatus,
            @RequestParam(required = false) String ticketNo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return financeService.list(orderId, financeStatus, ticketNo, page, size);
    }

    @PostMapping("/{financeId}/pay")
    public FinanceRecordVO pay(@PathVariable Long financeId) {
        return financeService.confirmPay(financeId);
    }
}
