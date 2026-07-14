package com.office.orders.config;

import com.office.orders.entity.Item;
import com.office.orders.entity.Role;
import com.office.orders.entity.User;
import com.office.orders.repo.ItemRepository;
import com.office.orders.repo.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository, ItemRepository itemRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("creator1")) {
            User creator = new User();
            creator.setUsername("creator1");
            creator.setPasswordHash(passwordEncoder.encode("password"));
            creator.setRole(Role.CREATOR);
            userRepository.save(creator);
        }
        if (!userRepository.existsByUsername("purchaser1")) {
            User purchaser = new User();
            purchaser.setUsername("purchaser1");
            purchaser.setPasswordHash(passwordEncoder.encode("password"));
            purchaser.setRole(Role.PURCHASER);
            userRepository.save(purchaser);
        }
        if (itemRepository.count() == 0) {
            for (String name : new String[] {
                "A4 Paper Ream",
                "Ballpoint Pens (Box)",
                "Sticky Notes",
                "Whiteboard Markers",
                "Stapler",
                "Printer Toner",
                "Notebooks",
                "Desk Organizer"
            }) {
                Item item = new Item();
                item.setName(name);
                itemRepository.save(item);
            }
        }
    }
}
