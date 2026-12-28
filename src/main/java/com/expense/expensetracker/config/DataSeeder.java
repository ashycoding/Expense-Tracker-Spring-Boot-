package com.expense.expensetracker.config;

import com.expense.expensetracker.model.Expense;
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
    private final boolean seedSampleData;

    public DataSeeder(
            ExpenseRepository expenseRepository,
            @Value("${app.seed-sample-data:true}") boolean seedSampleData
    ) {
        this.expenseRepository = expenseRepository;
        this.seedSampleData = seedSampleData;
    }

    @Override
    public void run(String... args) {
        if (!seedSampleData || expenseRepository.count() > 0) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<Expense> samples = List.of(
                new Expense("Weekly groceries & vegetables", new BigDecimal("1850.50"), "Food", today.minusDays(2)),
                new Expense("Metro smart card recharge", new BigDecimal("600.00"), "Travel", today.minusDays(4)),
                new Expense("Broadband internet bill", new BigDecimal("999.00"), "Utilities", today.minusDays(7)),
                new Expense("Java & Spring Boot reference book", new BigDecimal("1249.00"), "Education", today.minusDays(12)),
                new Expense("Coffee with team", new BigDecimal("420.00"), "Food", today.minusDays(15)),
                new Expense("Monthly electricity bill", new BigDecimal("2340.75"), "Utilities", today.minusMonths(1).withDayOfMonth(10)),
                new Expense("Running shoes", new BigDecimal("3499.00"), "Shopping", today.minusMonths(1).withDayOfMonth(18)),
                new Expense("Annual health checkup", new BigDecimal("1800.00"), "Health", today.minusMonths(2).withDayOfMonth(9)),
                new Expense("Cab to airport", new BigDecimal("850.00"), "Travel", today.minusMonths(2).withDayOfMonth(21)),
                new Expense("Movie & dinner outing", new BigDecimal("1150.00"), "Entertainment", today.minusMonths(3).withDayOfMonth(14))
        );

        expenseRepository.saveAll(samples);
        log.info("Seeded {} sample expense records", samples.size());
    }
}
