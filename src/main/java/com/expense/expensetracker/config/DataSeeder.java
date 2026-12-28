package com.expense.expensetracker.config;

import com.expense.expensetracker.model.Budget;
import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.repository.BudgetRepository;
import com.expense.expensetracker.repository.ExpenseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ExpenseRepository expenseRepository;
    private final BudgetRepository budgetRepository;
    private final boolean seedSampleData;

    public DataSeeder(
            ExpenseRepository expenseRepository,
            BudgetRepository budgetRepository,
            @Value("${app.seed-sample-data:true}") boolean seedSampleData
    ) {
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
        this.seedSampleData = seedSampleData;
    }

    @Override
    public void run(String... args) {
        if (!seedSampleData) {
            return;
        }

        if (expenseRepository.count() == 0) {
            LocalDate today = LocalDate.now();
            List<Expense> samples = List.of(
                    new Expense("Weekly groceries & vegetables", new BigDecimal("1850.50"), "Food", "UPI", today.minusDays(2)),
                    new Expense("Metro smart card recharge", new BigDecimal("600.00"), "Travel", "UPI", today.minusDays(4)),
                    new Expense("Broadband internet bill", new BigDecimal("999.00"), "Utilities", "Net Banking", today.minusDays(7)),
                    new Expense("Java & Spring Boot reference book", new BigDecimal("1249.00"), "Education", "Credit Card", today.minusDays(11)),
                    new Expense("Coffee & snacks with team", new BigDecimal("620.00"), "Food", "Cash", today.minusDays(14)),
                    new Expense("Monthly electricity bill", new BigDecimal("2340.75"), "Utilities", "Net Banking", today.minusMonths(1).withDayOfMonth(10)),
                    new Expense("Running shoes", new BigDecimal("3499.00"), "Shopping", "Credit Card", today.minusMonths(1).withDayOfMonth(18)),
                    new Expense("Annual health checkup", new BigDecimal("1800.00"), "Health", "Debit Card", today.minusMonths(2).withDayOfMonth(9)),
                    new Expense("Cab to airport", new BigDecimal("850.00"), "Travel", "UPI", today.minusMonths(2).withDayOfMonth(21)),
                    new Expense("Movie & dinner outing", new BigDecimal("1150.00"), "Entertainment", "Credit Card", today.minusMonths(3).withDayOfMonth(14))
            );
            expenseRepository.saveAll(samples);
            log.info("Seeded {} sample expense records", samples.size());
        }

        if (budgetRepository.count() == 0) {
            List<Budget> budgets = List.of(
                    new Budget(Budget.OVERALL_KEY, new BigDecimal("8000.00")),
                    new Budget("Food", new BigDecimal("2200.00")),      // >100% alert
                    new Budget("Utilities", new BigDecimal("1200.00")), // >80% warning
                    new Budget("Education", new BigDecimal("2000.00"))  // on track
            );
            budgetRepository.saveAll(budgets);
            log.info("Seeded {} sample monthly budgets", budgets.size());
        }
    }
}
