package org.example.controller;

import org.example.dto.CreateTicketRequest;
import org.example.dto.PageResult;
import org.example.dto.TicketVO;
import org.example.service.TicketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @PostMapping
    public TicketVO createTicket(@RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }
}
