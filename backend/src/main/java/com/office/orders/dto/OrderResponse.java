package com.office.orders.dto;

import com.office.orders.entity.OrderItem;
import com.office.orders.entity.SupplyOrder;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class OrderResponse {
    private Long id;
    private String status;
    private LocalDate expiryDate;
    private String txnRef;
    private String note;
    private String createdBy;
    private Instant createdAt;
    private Instant updatedAt;
    private List<LineItem> items;

    public static OrderResponse from(SupplyOrder order) {
        OrderResponse r = new OrderResponse();
        r.id = order.getId();
        r.status = order.getStatus().name();
        r.expiryDate = order.getExpiryDate();
        r.txnRef = order.getTxnRef();
        r.note = order.getNote();
        r.createdBy = order.getCreatedBy().getUsername();
        r.createdAt = order.getCreatedAt();
        r.updatedAt = order.getUpdatedAt();
        r.items = order.getItems().stream()
                .map(LineItem::from)
                .toList();
        return r;
    }

    public Long getId() {
        return id;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public String getTxnRef() {
        return txnRef;
    }

    public String getNote() {
        return note;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<LineItem> getItems() {
        return items;
    }

    public static class LineItem {
        private Long itemId;
        private String itemName;
        private int quantity;

        public static LineItem from(OrderItem oi) {
            LineItem li = new LineItem();
            li.itemId = oi.getItem().getId();
            li.itemName = oi.getItem().getName();
            li.quantity = oi.getQuantity();
            return li;
        }

        public Long getItemId() {
            return itemId;
        }

        public String getItemName() {
            return itemName;
        }

        public int getQuantity() {
            return quantity;
        }
    }
}
