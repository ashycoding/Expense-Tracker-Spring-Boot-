package com.expense.expensetracker.controller;

import com.expense.expensetracker.model.Budget;
import com.expense.expensetracker.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetApiController {

    private final BudgetService budgetService;

    public BudgetApiController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public List<BudgetService.BudgetStatus> list(@RequestParam(required = false) String month) {
        YearMonth target = (month != null && !month.isBlank()) ? YearMonth.parse(month) : YearMonth.now();
        return budgetService.getBudgetStatuses(target);
    }

    @PutMapping
    public Budget upsert(@Valid @RequestBody Budget budget) {
        return budgetService.upsertBudget(budget.getCategory(), budget.getMonthlyLimit());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        budgetService.deleteBudget(id);
        return ResponseEntity.noContent().build();
    }
}
