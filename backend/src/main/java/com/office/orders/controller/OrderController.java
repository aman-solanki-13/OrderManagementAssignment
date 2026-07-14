package com.office.orders.controller;

import com.office.orders.dto.OrderRequest;
import com.office.orders.dto.OrderResponse;
import com.office.orders.dto.TxnNoteRequest;
import com.office.orders.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<OrderResponse> list() {
        return orderService.listOrders();
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @PostMapping
    public OrderResponse create(@Valid @RequestBody OrderRequest request) {
        return orderService.create(request);
    }

    @PutMapping("/{id}")
    public OrderResponse update(@PathVariable Long id, @Valid @RequestBody OrderRequest request) {
        return orderService.update(id, request);
    }

    @PostMapping("/{id}/submit")
    public OrderResponse submit(@PathVariable Long id) {
        return orderService.submit(id);
    }

    @PostMapping("/{id}/complete")
    public OrderResponse complete(@PathVariable Long id, @Valid @RequestBody TxnNoteRequest request) {
        return orderService.complete(id, request.getValue());
    }

    @PostMapping("/{id}/reject")
    public OrderResponse reject(@PathVariable Long id, @Valid @RequestBody TxnNoteRequest request) {
        return orderService.reject(id, request.getValue());
    }

    @PostMapping("/{id}/return")
    public OrderResponse returnOrder(@PathVariable Long id, @Valid @RequestBody TxnNoteRequest request) {
        return orderService.returnOrder(id, request.getValue());
    }
}
