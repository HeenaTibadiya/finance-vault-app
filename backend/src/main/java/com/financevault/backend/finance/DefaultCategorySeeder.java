package com.financevault.backend.finance;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Component
public class DefaultCategorySeeder {

    private final CategoryRepository categoryRepository;

    public DefaultCategorySeeder(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public void seedDefaultCategories(UUID userId) {
        List<Category> defaults = List.of(
                new Category(userId, "Groceries", TransactionType.EXPENSE, "ti-shopping-cart", new BigDecimal("500.00")),
                new Category(userId, "Rent", TransactionType.EXPENSE, "ti-home", new BigDecimal("1200.00")),
                new Category(userId, "Utilities", TransactionType.EXPENSE, "ti-bolt", new BigDecimal("150.00")),
                new Category(userId, "Subscriptions", TransactionType.EXPENSE, "ti-device-tv", new BigDecimal("100.00")),
                new Category(userId, "Transport", TransactionType.EXPENSE, "ti-car", new BigDecimal("200.00")),
                new Category(userId, "Salary", TransactionType.INCOME, "ti-briefcase", null),
                new Category(userId, "Other", TransactionType.EXPENSE, "ti-tag", null)
        );

        categoryRepository.saveAll(defaults);
    }
}
