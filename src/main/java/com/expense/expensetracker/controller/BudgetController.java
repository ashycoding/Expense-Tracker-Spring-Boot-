package com.expense.expensetracker.controller;

import com.expense.expensetracker.model.Budget;
import com.expense.expensetracker.service.BudgetService;
import com.expense.expensetracker.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/budgets")
public class BudgetController {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public String viewBudgets(Model model) {
        YearMonth current = YearMonth.now();
        model.addAttribute("monthLabel", current.format(MONTH_FMT));
        model.addAttribute("statuses", budgetService.getBudgetStatuses(current));
        model.addAttribute("budget", new Budget());
        model.addAttribute("budgetCategories", buildCategoryChoices());
        return "budgets";
    }

    @PostMapping
    public String saveBudget(
            @Valid @ModelAttribute("budget") Budget budget,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            YearMonth current = YearMonth.now();
            model.addAttribute("monthLabel", current.format(MONTH_FMT));
            model.addAttribute("statuses", budgetService.getBudgetStatuses(current));
            model.addAttribute("budgetCategories", buildCategoryChoices());
            return "budgets";
        }
        budgetService.upsertBudget(budget.getCategory(), budget.getMonthlyLimit());
        redirectAttributes.addFlashAttribute("successMessage",
                "Monthly budget saved for " + budget.getCategory() + ".");
        return "redirect:/budgets";
    }

    @PostMapping("/{id}/delete")
    public String deleteBudget(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        budgetService.deleteBudget(id);
        redirectAttributes.addFlashAttribute("successMessage", "Budget limit removed.");
        return "redirect:/budgets";
    }

    private List<String> buildCategoryChoices() {
        List<String> list = new ArrayList<>();
        list.add(Budget.OVERALL_KEY);
        list.addAll(ExpenseService.DEFAULT_CATEGORIES);
        return list;
    }
}
