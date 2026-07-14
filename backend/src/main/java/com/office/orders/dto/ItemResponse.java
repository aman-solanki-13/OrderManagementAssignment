package com.office.orders.dto;

import com.office.orders.entity.Item;

public class ItemResponse {
    private Long id;
    private String name;

    public ItemResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public static ItemResponse from(Item item) {
        return new ItemResponse(item.getId(), item.getName());
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
