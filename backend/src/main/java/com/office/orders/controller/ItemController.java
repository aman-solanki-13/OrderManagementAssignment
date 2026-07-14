package com.office.orders.controller;

import com.office.orders.dto.ItemResponse;
import com.office.orders.repo.ItemRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemRepository itemRepository;

    public ItemController(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @GetMapping
    public List<ItemResponse> list() {
        return itemRepository.findAll().stream().map(ItemResponse::from).toList();
    }
}
