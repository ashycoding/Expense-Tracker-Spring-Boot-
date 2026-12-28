package com.expense.expensetracker.controller;

import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.service.BudgetService;
import com.expense.expensetracker.service.ExpenseService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
public class ExpenseController {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final ExpenseService expenseService;
    private final BudgetService budgetService;

    public ExpenseController(ExpenseService expenseService, BudgetService budgetService) {
        this.expenseService = expenseService;
        this.budgetService = budgetService;
    }

    @GetMapping("/")
    public String viewHome(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value = "sort", defaultValue = "date") String sort,
            @RequestParam(value = "dir", defaultValue = "desc") String dir,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "8") int size,
            Model model
    ) {
        Page<Expense> expensePage = expenseService.findExpenses(keyword, category, from, to, sort, dir, page, size);
        BigDecimal filteredTotal = expenseService.sumFiltered(keyword, category, from, to);
        long totalCount = expensePage.getTotalElements();
        BigDecimal filteredAvg = totalCount > 0
                ? filteredTotal.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        LocalDate today = LocalDate.now();
        model.addAttribute("expensePage", expensePage);
        model.addAttribute("expenses", expensePage.getContent());
        model.addAttribute("total", filteredTotal);
        model.addAttribute("average", filteredAvg);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("categories", ExpenseService.DEFAULT_CATEGORIES);

        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("category", category != null ? category : "");
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("monthStart", today.withDayOfMonth(1).toString());
        model.addAttribute("last30Start", today.minusDays(30).toString());
        model.addAttribute("todayStr", today.toString());
        model.addAttribute("hasFilters",
                (keyword != null && !keyword.isBlank()) ||
                        (category != null && !category.isBlank()) ||
                        from != null || to != null);

        return "index";
    }

    @GetMapping("/add")
    public String showAddForm(Model model) {
        Expense expense = new Expense();
        expense.setDate(LocalDate.now());
        expense.setPaymentMethod("UPI");
        model.addAttribute("expense", expense);
        model.addAttribute("categories", ExpenseService.DEFAULT_CATEGORIES);
        model.addAttribute("paymentMethods", ExpenseService.PAYMENT_METHODS);
        model.addAttribute("isEdit", false);
        return "form";
    }

    @PostMapping("/save")
    public String saveExpense(
            @Valid @ModelAttribute("expense") Expense expense,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", ExpenseService.DEFAULT_CATEGORIES);
            model.addAttribute("paymentMethods", ExpenseService.PAYMENT_METHODS);
            model.addAttribute("isEdit", expense.getId() != null);
            return "form";
        }

        if (expense.getId() == null) {
            expenseService.saveExpense(expense);
            redirectAttributes.addFlashAttribute("successMessage", "Expense added successfully.");
        } else {
            expenseService.updateExpense(expense.getId(), expense);
            redirectAttributes.addFlashAttribute("successMessage", "Expense updated successfully.");
        }
        return "redirect:/";
    }

    @GetMapping("/edit/{id}")
    public String showUpdateForm(@PathVariable("id") Long id, Model model) {
        Expense expense = expenseService.getExpenseById(id);
        model.addAttribute("expense", expense);
        model.addAttribute("categories", ExpenseService.DEFAULT_CATEGORIES);
        model.addAttribute("paymentMethods", ExpenseService.PAYMENT_METHODS);
        model.addAttribute("isEdit", true);
        return "form";
    }

    @PostMapping("/delete/{id}")
    public String deleteExpense(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        expenseService.deleteExpense(id);
        redirectAttributes.addFlashAttribute("successMessage", "Expense deleted.");
        return "redirect:/";
    }

    @GetMapping("/export/csv")
    public void exportToCSV(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletResponse response
    ) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=expenses.csv");
        response.setHeader("X-Content-Type-Options", "nosniff");
        expenseService.exportToCSV(response.getWriter(), keyword, category, from, to);
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        YearMonth currentMonth = YearMonth.now();
        ExpenseService.DashboardSummary summary = expenseService.getDashboardSummary();
        model.addAttribute("summary", summary);
        model.addAttribute("total", summary.total());
        model.addAttribute("average", summary.average());
        model.addAttribute("count", summary.count());
        model.addAttribute("categoryTotals", summary.categoryTotals());
        model.addAttribute("paymentMethodTotals", summary.paymentMethodTotals());
        model.addAttribute("monthlyTotals", summary.monthlyTotals());
        model.addAttribute("mostRecent", summary.mostRecent());
        model.addAttribute("highest", summary.highest());
        model.addAttribute("mostFrequentCategory", summary.mostFrequentCategory());
        model.addAttribute("budgetStatuses", budgetService.getBudgetStatuses(currentMonth));
        model.addAttribute("currentMonthLabel", currentMonth.format(MONTH_FMT));
        return "dashboard";
    }
}
