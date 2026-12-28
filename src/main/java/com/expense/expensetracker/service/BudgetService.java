package com.expense.expensetracker.service;

import com.expense.expensetracker.exception.ResourceNotFoundException;
import com.expense.expensetracker.model.Budget;
import com.expense.expensetracker.repository.BudgetRepository;
import com.expense.expensetracker.repository.ExpenseRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ExpenseRepository expenseRepository;

    public BudgetService(BudgetRepository budgetRepository, ExpenseRepository expenseRepository) {
        this.budgetRepository = budgetRepository;
        this.expenseRepository = expenseRepository;
    }

    public List<BudgetStatus> getBudgetStatuses(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        BigDecimal overallSpent = expenseRepository.sumBetween(start, end);
        Map<String, BigDecimal> spentByCategory = new HashMap<>();
        for (Object[] row : expenseRepository.aggregateByCategoryBetween(start, end)) {
            String cat = row[0] == null ? "Uncategorized" : String.valueOf(row[0]);
            BigDecimal sum = row[1] instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(row[1]));
            spentByCategory.put(cat.toLowerCase(Locale.ENGLISH), sum);
        }

        List<Budget> budgets = budgetRepository.findAll(Sort.by(Sort.Direction.ASC, "category"));
        budgets.sort(Comparator.comparing((Budget b) -> !Budget.OVERALL_KEY.equalsIgnoreCase(b.getCategory()))
                .thenComparing(Budget::getCategory, String.CASE_INSENSITIVE_ORDER));

        List<BudgetStatus> result = new ArrayList<>();
        for (Budget b : budgets) {
            boolean isOverall = Budget.OVERALL_KEY.equalsIgnoreCase(b.getCategory());
            BigDecimal spent = (isOverall
                    ? overallSpent
                    : spentByCategory.getOrDefault(b.getCategory().toLowerCase(Locale.ENGLISH), BigDecimal.ZERO))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal limit = b.getMonthlyLimit().setScale(2, RoundingMode.HALF_UP);
            BigDecimal remaining = limit.subtract(spent).setScale(2, RoundingMode.HALF_UP);
            double pct = limit.signum() > 0
                    ? spent.multiply(BigDecimal.valueOf(100)).divide(limit, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;

            String state = pct >= 100.0 ? "OVER" : (pct >= 80.0 ? "WARN" : "OK");
            result.add(new BudgetStatus(b.getId(), b.getCategory(), limit, spent, remaining, pct, Math.min(pct, 100.0), state));
        }
        return result;
    }

    @Transactional
    public Budget upsertBudget(String category, BigDecimal monthlyLimit) {
        String normalized = category.trim();
        Budget budget = budgetRepository.findByCategoryIgnoreCase(normalized)
                .orElseGet(() -> new Budget(normalized, monthlyLimit));
        budget.setCategory(normalized);
        budget.setMonthlyLimit(monthlyLimit.setScale(2, RoundingMode.HALF_UP));
        return budgetRepository.save(budget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        if (!budgetRepository.existsById(id)) {
            throw new ResourceNotFoundException("Budget not found with ID: " + id);
        }
        budgetRepository.deleteById(id);
    }

    public record BudgetStatus(
            Long id,
            String category,
            BigDecimal limit,
            BigDecimal spent,
            BigDecimal remaining,
            double percentUsed,
            double barWidth,
            String state
    ) {
    }
}
