package com.financevault.backend.finance;

import com.financevault.backend.common.ResourceNotFoundException;
import com.financevault.backend.finance.dto.CategoryRequest;
import com.financevault.backend.finance.dto.CategoryResponse;
import com.financevault.backend.finance.dto.CategorySpendDto;
import com.financevault.backend.finance.dto.CategoryUpdateRequest;
import com.financevault.backend.finance.dto.DashboardSummaryResponse;
import com.financevault.backend.finance.dto.TransactionRequest;
import com.financevault.backend.finance.dto.TransactionResponse;
import com.financevault.backend.finance.dto.TrendPointDto;
import com.financevault.backend.vault.VaultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class FinanceService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final VaultRepository vaultRepository;

    public FinanceService(CategoryRepository categoryRepository,
                           TransactionRepository transactionRepository,
                           VaultRepository vaultRepository) {
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.vaultRepository = vaultRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(UUID userId) {
        return categoryRepository.findByUserIdOrderByNameAsc(userId).stream()
                .map(this::toCategoryResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(UUID userId, CategoryRequest request) {
        if (categoryRepository.existsByUserIdAndNameIgnoreCase(userId, request.name())) {
            throw new IllegalArgumentException("A category named '" + request.name() + "' already exists");
        }

        Category category = new Category(
                userId,
                request.name(),
                request.type(),
                request.icon() == null || request.icon().isBlank() ? "ti-tag" : request.icon(),
                request.monthlyBudget()
        );

        return toCategoryResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(UUID userId, UUID categoryId, CategoryUpdateRequest request) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (!category.getName().equalsIgnoreCase(request.name())
                && categoryRepository.existsByUserIdAndNameIgnoreCase(userId, request.name())) {
            throw new IllegalArgumentException("A category named '" + request.name() + "' already exists");
        }

        category.setName(request.name());
        category.setIcon(request.icon() == null || request.icon().isBlank() ? category.getIcon() : request.icon());
        category.setMonthlyBudget(request.monthlyBudget());

        return toCategoryResponse(category);
    }

    @Transactional(readOnly = true)
    public List<TrendPointDto> getSpendingTrend(UUID userId, int months) {
        List<Transaction> all = transactionRepository.findByUserIdOrderByOccurredAtDescCreatedAtDesc(userId);

        YearMonth end = YearMonth.now();
        YearMonth start = end.minusMonths(months - 1L);

        Map<YearMonth, BigDecimal[]> totals = new LinkedHashMap<>();
        for (YearMonth cursor = start; !cursor.isAfter(end); cursor = cursor.plusMonths(1)) {
            totals.put(cursor, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        for (Transaction tx : all) {
            BigDecimal[] bucket = totals.get(YearMonth.from(tx.getOccurredAt()));
            if (bucket == null) {
                continue;
            }
            if (tx.getType() == TransactionType.INCOME) {
                bucket[0] = bucket[0].add(tx.getAmount());
            } else {
                bucket[1] = bucket[1].add(tx.getAmount());
            }
        }

        return totals.entrySet().stream()
                .map(entry -> new TrendPointDto(entry.getKey().toString(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listTransactions(UUID userId) {
        Map<UUID, Category> categoriesById = categoriesById(userId);
        return transactionRepository.findByUserIdOrderByOccurredAtDescCreatedAtDesc(userId).stream()
                .map(tx -> toTransactionResponse(tx, categoriesById))
                .toList();
    }

    @Transactional
    public TransactionResponse createTransaction(UUID userId, TransactionRequest request) {
        Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Transaction transaction = new Transaction(userId, category.getId(), request.type(),
                request.amount(), request.description(), request.occurredAt());
        transaction = transactionRepository.save(transaction);

        return toTransactionResponse(transaction, Map.of(category.getId(), category));
    }

    @Transactional
    public void deleteTransaction(UUID userId, UUID transactionId) {
        transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        transactionRepository.deleteByIdAndUserId(transactionId, userId);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(UUID userId) {
        Map<UUID, Category> categoriesById = categoriesById(userId);
        List<Transaction> allTransactions = transactionRepository.findByUserIdOrderByOccurredAtDescCreatedAtDesc(userId);

        YearMonth currentMonth = YearMonth.now();
        List<Transaction> thisMonth = allTransactions.stream()
                .filter(tx -> YearMonth.from(tx.getOccurredAt()).equals(currentMonth))
                .toList();

        BigDecimal totalBalance = allTransactions.stream()
                .map(this::signedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal spentThisMonth = thisMonth.stream()
                .filter(tx -> tx.getType() == TransactionType.EXPENSE)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalMonthlyBudget = categoriesById.values().stream()
                .map(Category::getMonthlyBudget)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal budgetLeft = totalMonthlyBudget.subtract(spentThisMonth);

        long vaultItemCount = vaultRepository.countByUserId(userId);

        List<CategorySpendDto> categorySpend = buildCategorySpend(thisMonth, categoriesById);

        List<TransactionResponse> recent = allTransactions.stream()
                .limit(5)
                .map(tx -> toTransactionResponse(tx, categoriesById))
                .toList();

        return new DashboardSummaryResponse(totalBalance, spentThisMonth, budgetLeft, vaultItemCount,
                categorySpend, recent);
    }

    private BigDecimal signedAmount(Transaction tx) {
        return tx.getType() == TransactionType.INCOME ? tx.getAmount() : tx.getAmount().negate();
    }

    private List<CategorySpendDto> buildCategorySpend(List<Transaction> thisMonth, Map<UUID, Category> categoriesById) {
        Map<UUID, BigDecimal> spendByCategory = thisMonth.stream()
                .filter(tx -> tx.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(Transaction::getCategoryId,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));

        return spendByCategory.entrySet().stream()
                .map(entry -> {
                    Category category = categoriesById.get(entry.getKey());
                    BigDecimal spent = entry.getValue();
                    int percent = computePercent(spent, category == null ? null : category.getMonthlyBudget());
                    return new CategorySpendDto(category == null ? "Uncategorized" : category.getName(), spent, percent);
                })
                .sorted(Comparator.comparing(CategorySpendDto::amount).reversed())
                .toList();
    }

    private int computePercent(BigDecimal spent, BigDecimal budget) {
        if (budget == null || budget.compareTo(BigDecimal.ZERO) <= 0) {
            return 100;
        }
        BigDecimal ratio = spent.divide(budget, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
        return ratio.min(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private Map<UUID, Category> categoriesById(UUID userId) {
        return categoryRepository.findByUserIdOrderByNameAsc(userId).stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
    }

    private CategoryResponse toCategoryResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(),
                category.getIcon(), category.getMonthlyBudget());
    }

    private TransactionResponse toTransactionResponse(Transaction tx, Map<UUID, Category> categoriesById) {
        Category category = categoriesById.get(tx.getCategoryId());
        return new TransactionResponse(tx.getId(), tx.getCategoryId(),
                category == null ? "Uncategorized" : category.getName(),
                category == null ? "ti-tag" : category.getIcon(),
                tx.getType(), tx.getAmount(), tx.getDescription(), tx.getOccurredAt());
    }
}
