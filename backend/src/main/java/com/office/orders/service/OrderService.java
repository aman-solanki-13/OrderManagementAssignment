package com.office.orders.service;

import com.office.orders.dto.OrderItemRequest;
import com.office.orders.dto.OrderRequest;
import com.office.orders.dto.OrderResponse;
import com.office.orders.entity.*;
import com.office.orders.exception.ApiException;
import com.office.orders.exception.ConflictException;
import com.office.orders.repo.ItemRepository;
import com.office.orders.repo.OrderRepository;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ItemRepository itemRepository;
    private final AuthService authService;

    public OrderService(OrderRepository orderRepository, ItemRepository itemRepository, AuthService authService) {
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
        this.authService = authService;
    }

    public List<OrderResponse> listOrders() {
        User user = authService.currentUser();
        List<SupplyOrder> orders;
        if (user.getRole() == Role.CREATOR) {
            orders = orderRepository.findByCreatedByOrderByUpdatedAtDesc(user);
        } else {
            orders = orderRepository.findByStatusInOrderByUpdatedAtDesc(
                    List.of(OrderStatus.SUBMITTED, OrderStatus.COMPLETED, OrderStatus.REJECTED, OrderStatus.RETURNED));
        }
        return orders.stream().map(OrderResponse::from).toList();
    }

    public OrderResponse getOrder(Long id) {
        return OrderResponse.from(loadVisible(id));
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        User user = authService.currentUser();
        if (user.getRole() != Role.CREATOR) {
            throw new ApiException("Only creators can create orders");
        }
        SupplyOrder order = new SupplyOrder();
        order.setCreatedBy(user);
        order.setStatus(OrderStatus.DRAFT);
        applyItems(order, request);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse update(Long id, OrderRequest request) {
        SupplyOrder order = loadOwnedEditable(id);
        applyItems(order, request);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse submit(Long id) {
        SupplyOrder order = loadOwnedEditable(id);
        assertNotExpired(order);
        if (order.getItems().isEmpty()) {
            throw new ApiException("Order must have at least one item");
        }
        assertNoDuplicateItemsAcrossActiveOrders(order);
        order.setStatus(OrderStatus.SUBMITTED);
        order.setNote(null);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse complete(Long id, String txnRef) {
        SupplyOrder order = loadSubmittedForPurchaser(id);
        assertNotExpired(order);
        order.setStatus(OrderStatus.COMPLETED);
        order.setTxnRef(txnRef);
        order.setNote(null);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse reject(Long id, String note) {
        SupplyOrder order = loadSubmittedForPurchaser(id);
        order.setStatus(OrderStatus.REJECTED);
        order.setNote(note);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse returnOrder(Long id, String note) {
        SupplyOrder order = loadSubmittedForPurchaser(id);
        order.setStatus(OrderStatus.RETURNED);
        order.setNote(note);
        return OrderResponse.from(orderRepository.save(order));
    }

    private void applyItems(SupplyOrder order, OrderRequest request) {
        order.setExpiryDate(request.getExpiryDate());

        Set<Long> seen = new HashSet<>();
        for (OrderItemRequest line : request.getItems()) {
            if (!seen.add(line.getItemId())) {
                throw new ApiException("Duplicate item in order: " + line.getItemId());
            }
        }

        order.getItems().clear();
        for (OrderItemRequest line : request.getItems()) {
            Item item = itemRepository.findById(line.getItemId())
                    .orElseThrow(() -> new ApiException("Item not found: " + line.getItemId()));
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setItem(item);
            oi.setQuantity(line.getQuantity());
            order.getItems().add(oi);
        }
    }

    private void assertNoDuplicateItemsAcrossActiveOrders(SupplyOrder order) {
        List<Long> itemIds = order.getItems().stream()
                .map(oi -> oi.getItem().getId())
                .toList();
        List<SupplyOrder> conflicts = orderRepository.findConflictingOrders(
                List.of(OrderStatus.SUBMITTED, OrderStatus.RETURNED),
                itemIds,
                order.getId());
        if (!conflicts.isEmpty()) {
            String names = conflicts.stream()
                    .flatMap(o -> o.getItems().stream())
                    .filter(oi -> itemIds.contains(oi.getItem().getId()))
                    .map(oi -> oi.getItem().getName())
                    .distinct()
                    .collect(Collectors.joining(", "));
            throw new ConflictException(
                    "These items are already on another submitted/returned order: " + names);
        }
    }

    private void assertNotExpired(SupplyOrder order) {
        if (order.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ApiException("Order has expired");
        }
    }

    private SupplyOrder loadVisible(Long id) {
        SupplyOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ApiException("Order not found"));
        User user = authService.currentUser();
        if (user.getRole() == Role.CREATOR && !order.getCreatedBy().getId().equals(user.getId())) {
            throw new ApiException("Not allowed to view this order");
        }
        if (user.getRole() == Role.PURCHASER && order.getStatus() == OrderStatus.DRAFT) {
            throw new ApiException("Not allowed to view draft orders");
        }
        return order;
    }

    private SupplyOrder loadOwnedEditable(Long id) {
        User user = authService.currentUser();
        if (user.getRole() != Role.CREATOR) {
            throw new ApiException("Only creators can edit orders");
        }
        SupplyOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ApiException("Order not found"));
        if (!order.getCreatedBy().getId().equals(user.getId())) {
            throw new ApiException("Only the creator can edit this order");
        }
        if (order.getStatus() != OrderStatus.DRAFT && order.getStatus() != OrderStatus.RETURNED) {
            throw new ApiException("Order can only be edited in DRAFT or RETURNED status");
        }
        return order;
    }

    private SupplyOrder loadSubmittedForPurchaser(Long id) {
        User user = authService.currentUser();
        if (user.getRole() != Role.PURCHASER) {
            throw new ApiException("Only purchasers can perform this action");
        }
        SupplyOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ApiException("Order not found"));
        if (order.getStatus() != OrderStatus.SUBMITTED) {
            throw new ApiException("Only SUBMITTED orders can be processed");
        }
        return order;
    }
}
