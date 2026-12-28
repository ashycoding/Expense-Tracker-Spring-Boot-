package com.expense.expensetracker;

import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.repository.BudgetRepository;
import com.expense.expensetracker.repository.ExpenseRepository;
import com.expense.expensetracker.service.BudgetService;
import com.expense.expensetracker.service.ExpenseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BudgetFeatureTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
        budgetRepository.deleteAll();
    }

    @Test
    void computesBudgetAlertStatesAccurately() {
        LocalDate today = LocalDate.now();
        expenseService.saveExpense(new Expense("Groceries", new BigDecimal("2500.00"), "Food", "UPI", today));
        expenseService.saveExpense(new Expense("Internet", new BigDecimal("900.00"), "Utilities", "Net Banking", today));
        expenseService.saveExpense(new Expense("Books", new BigDecimal("500.00"), "Education", "Credit Card", today));

        budgetService.upsertBudget("Overall", new BigDecimal("5000.00"));   // 78% -> OK
        budgetService.upsertBudget("Food", new BigDecimal("2000.00"));      // 125% -> OVER
        budgetService.upsertBudget("Utilities", new BigDecimal("1000.00")); // 90% -> WARN
        budgetService.upsertBudget("Education", new BigDecimal("2000.00")); // 25% -> OK

        List<BudgetService.BudgetStatus> statuses = budgetService.getBudgetStatuses(YearMonth.now());
        assertEquals(4, statuses.size());
        assertEquals("Overall", statuses.get(0).category());
        assertEquals("OK", statuses.get(0).state());
        assertEquals("OK", statuses.stream().filter(s -> s.category().equals("Education")).findFirst().orElseThrow().state());
        assertEquals("OVER", statuses.stream().filter(s -> s.category().equals("Food")).findFirst().orElseThrow().state());
        assertEquals("WARN", statuses.stream().filter(s -> s.category().equals("Utilities")).findFirst().orElseThrow().state());
    }

    @Test
    void supportsFilteredCsvExportAndPaymentMethodTotals() {
        LocalDate today = LocalDate.now();
        expenseService.saveExpense(new Expense("Lunch", new BigDecimal("350.00"), "Food", "Cash", today));
        expenseService.saveExpense(new Expense("Train ticket", new BigDecimal("900.00"), "Travel", "UPI", today));

        StringWriter sw = new StringWriter();
        expenseService.exportToCSV(new PrintWriter(sw), null, "Food", null, null);
        String csv = sw.toString();
        assertTrue(csv.contains("Lunch"));
        assertTrue(csv.contains("Cash"));
        assertFalse(csv.contains("Train ticket"));

        var summary = expenseService.getDashboardSummary();
        assertEquals(new BigDecimal("900.00"), summary.paymentMethodTotals().get("UPI"));
        assertEquals(new BigDecimal("350.00"), summary.paymentMethodTotals().get("Cash"));
    }

    @Test
    void rendersBudgetsPageAndSavesBudget() throws Exception {
        mockMvc.perform(post("/budgets")
                        .param("category", "Food")
                        .param("monthlyLimit", "3000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/budgets"));

        mockMvc.perform(get("/budgets"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Monthly Budgets")))
                .andExpect(content().string(containsString("Food")));
    }
}
