package com.financevault.backend.finance;

import com.financevault.backend.auth.User;
import com.financevault.backend.finance.dto.CategoryRequest;
import com.financevault.backend.finance.dto.CategoryResponse;
import com.financevault.backend.finance.dto.CategoryUpdateRequest;
import com.financevault.backend.finance.dto.DashboardSummaryResponse;
import com.financevault.backend.finance.dto.TransactionRequest;
import com.financevault.backend.finance.dto.TransactionResponse;
import com.financevault.backend.finance.dto.TrendPointDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @GetMapping("/dashboard")
    public DashboardSummaryResponse dashboard(@AuthenticationPrincipal User user) {
        return financeService.getDashboardSummary(user.getId());
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories(@AuthenticationPrincipal User user) {
        return financeService.listCategories(user.getId());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@AuthenticationPrincipal User user, @Valid @RequestBody CategoryRequest request) {
        return financeService.createCategory(user.getId(), request);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@AuthenticationPrincipal User user, @PathVariable UUID id,
                                            @Valid @RequestBody CategoryUpdateRequest request) {
        return financeService.updateCategory(user.getId(), id, request);
    }

    @GetMapping("/trend")
    public List<TrendPointDto> trend(@AuthenticationPrincipal User user,
                                      @RequestParam(defaultValue = "6") int months) {
        return financeService.getSpendingTrend(user.getId(), months);
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> transactions(@AuthenticationPrincipal User user) {
        return financeService.listTransactions(user.getId());
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createTransaction(@AuthenticationPrincipal User user,
                                                  @Valid @RequestBody TransactionRequest request) {
        return financeService.createTransaction(user.getId(), request);
    }

    @DeleteMapping("/transactions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        financeService.deleteTransaction(user.getId(), id);
    }
}
