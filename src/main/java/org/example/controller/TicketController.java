package org.example.controller;

import org.example.dto.CreateTicketRequest;
import org.example.dto.PageResult;
import org.example.dto.TicketActionRequest;
import org.example.dto.TicketApprovalLogVO;
import org.example.dto.TicketVO;
import org.example.service.TicketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public PageResult<TicketVO> listTickets(
            @RequestParam(required = false) String ticketNo,
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String ticketStatus,
            @RequestParam(required = false) String platformName,
            @RequestParam(required = false) String shopName,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ticketService.listTickets(ticketNo, orderId, ticketStatus, platformName, shopName, page, size);
    }

    @GetMapping("/{ticketId}/approval-logs")
    public List<TicketApprovalLogVO> approvalLogs(@PathVariable Long ticketId) {
        return ticketService.listApprovalTimeline(ticketId);
    }

    @PostMapping
    public TicketVO createTicket(@RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }

    @PostMapping("/{ticketId}/submit-approval")
    public TicketVO submitApproval(@PathVariable Long ticketId,
                                   @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.submitApproval(ticketId, request);
    }

    @PostMapping("/{ticketId}/approve")
    public TicketVO approve(@PathVariable Long ticketId,
                            @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.approve(ticketId, request);
    }

    @PostMapping("/{ticketId}/reject")
    public TicketVO reject(@PathVariable Long ticketId,
                           @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.reject(ticketId, request);
    }

    @PostMapping("/{ticketId}/start-operation")
    public TicketVO startOperation(@PathVariable Long ticketId,
                                   @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.startOperation(ticketId, request);
    }

    @PostMapping("/{ticketId}/complete-operation")
    public TicketVO completeOperation(@PathVariable Long ticketId,
                                      @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.completeOperation(ticketId, request);
    }

    @PostMapping("/{ticketId}/start-payment")
    public TicketVO startPayment(@PathVariable Long ticketId,
                                 @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.startPayment(ticketId, request);
    }

    @PostMapping("/{ticketId}/start-shipment")
    public TicketVO startShipment(@PathVariable Long ticketId,
                                  @RequestBody(required = false) TicketActionRequest request) {
        return ticketService.startShipment(ticketId, request);
    }
}
