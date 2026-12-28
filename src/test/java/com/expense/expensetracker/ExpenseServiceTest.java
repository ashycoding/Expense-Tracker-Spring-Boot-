package com.expense.expensetracker;

import com.expense.expensetracker.exception.ResourceNotFoundException;
import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.repository.ExpenseRepository;
import com.expense.expensetracker.service.ExpenseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ExpenseServiceTest {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private ExpenseRepository expenseRepository;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
    }

    @Test
    void dashboardSummaryHandlesEmptyDatabaseWithoutCrashing() {
        ExpenseService.DashboardSummary summary = expenseService.getDashboardSummary();
        assertEquals(new BigDecimal("0.00"), summary.total());
        assertEquals(new BigDecimal("0.00"), summary.average());
        assertEquals(0L, summary.count());
        assertNull(summary.mostRecent());
        assertNull(summary.highest());
        assertEquals("N/A", summary.mostFrequentCategory());
        assertTrue(summary.categoryTotals().isEmpty());
        assertTrue(summary.monthlyTotals().isEmpty());
    }

    @Test
    void calculatesExactBigDecimalTotalsAndChronologicalMonths() {
        expenseService.saveExpense(new Expense("Coffee", new BigDecimal("100.10"), "Food", LocalDate.of(2026, 2, 10)));
        expenseService.saveExpense(new Expense("Dinner", new BigDecimal("200.20"), "Food", LocalDate.of(2026, 1, 5)));
        expenseService.saveExpense(new Expense("Flight", new BigDecimal("500.00"), "Travel", LocalDate.of(2025, 12, 20)));

        ExpenseService.DashboardSummary summary = expenseService.getDashboardSummary();
        assertEquals(new BigDecimal("800.30"), summary.total());
        assertEquals(3L, summary.count());
        assertEquals("Food", summary.mostFrequentCategory());
        assertEquals("Flight", summary.highest().getDescription());
        assertEquals("Coffee", summary.mostRecent().getDescription());

        // Chronological order: Dec 2025 -> Jan 2026 -> Feb 2026 (NOT alphabetical!)
        List<String> monthKeys = List.copyOf(summary.monthlyTotals().keySet());
        assertEquals(List.of("Dec 2025", "Jan 2026", "Feb 2026"), monthKeys);
    }

    @Test
    void searchMatchesBothDescriptionAndCategory() {
        expenseService.saveExpense(new Expense("Weekly organic groceries", new BigDecimal("450.00"), "Food", LocalDate.of(2026, 3, 1)));
        expenseService.saveExpense(new Expense("Metro card", new BigDecimal("300.00"), "Travel", LocalDate.of(2026, 3, 2)));

        var byDesc = expenseService.findExpenses("organic", null, null, null, "date", "desc", 0, 10);
        assertEquals(1, byDesc.getTotalElements());
        assertEquals("Weekly organic groceries", byDesc.getContent().getFirst().getDescription());

        var byCat = expenseService.findExpenses("travel", null, null, null, "date", "desc", 0, 10);
        assertEquals(1, byCat.getTotalElements());
        assertEquals("Metro card", byCat.getContent().getFirst().getDescription());
    }

    @Test
    void csvExportNeutralizesFormulaInjectionAndQuotesProperly() {
        expenseService.saveExpense(new Expense("=SUM(A1:A2), \"test\"", new BigDecimal("50.00"), "Others", LocalDate.of(2026, 4, 1)));

        StringWriter sw = new StringWriter();
        expenseService.exportToCSV(new PrintWriter(sw));
        String csv = sw.toString();

        assertTrue(csv.contains("\"'=SUM(A1:A2), \"\"test\"\"\""));
        assertTrue(csv.contains("50.00"));
    }

    @Test
    void throwsNotFoundForMissingExpenseId() {
        assertThrows(ResourceNotFoundException.class, () -> expenseService.getExpenseById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> expenseService.deleteExpense(99999L));
    }
}
