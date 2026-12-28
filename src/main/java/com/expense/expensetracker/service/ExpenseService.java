package com.expense.expensetracker.service;

import com.expense.expensetracker.exception.ResourceNotFoundException;
import com.expense.expensetracker.model.Expense;
import com.expense.expensetracker.repository.ExpenseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ExpenseService {

    public static final List<String> DEFAULT_CATEGORIES = List.of(
            "Food", "Travel", "Shopping", "Utilities", "Health", "Education", "Entertainment", "Others"
    );

    public static final List<String> PAYMENT_METHODS = List.of(
            "UPI", "Credit Card", "Debit Card", "Net Banking", "Cash"
    );

    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    public Page<Expense> findExpenses(
            String keyword,
            String category,
            LocalDate from,
            LocalDate to,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        String safeKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String safeCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        String allowedSort = switch (sortBy == null ? "date" : sortBy) {
            case "amount" -> "amount";
            case "category" -> "category";
            case "description" -> "description";
            case "paymentMethod" -> "paymentMethod";
            default -> "date";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, allowedSort).and(Sort.by(Sort.Direction.DESC, "id"));

        Pageable pageable = PageRequest.of(safePage, safeSize, sort);
        return expenseRepository.searchAndFilter(safeKeyword, safeCategory, from, to, pageable);
    }

    public BigDecimal sumFiltered(String keyword, String category, LocalDate from, LocalDate to) {
        String safeKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String safeCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        BigDecimal total = expenseRepository.sumFiltered(safeKeyword, safeCategory, from, to);
        return total == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : total.setScale(2, RoundingMode.HALF_UP);
    }

    public List<Expense> getAllExpenses() {
        return expenseRepository.findAll(Sort.by(Sort.Direction.DESC, "date", "id"));
    }

    public Expense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with ID: " + id));
    }

    @Transactional
    public Expense saveExpense(Expense expense) {
        if (expense.getAmount() != null) {
            expense.setAmount(expense.getAmount().setScale(2, RoundingMode.HALF_UP));
        }
        return expenseRepository.save(expense);
    }

    @Transactional
    public Expense updateExpense(Long id, Expense updated) {
        Expense existing = getExpenseById(id);
        existing.setDescription(updated.getDescription());
        existing.setAmount(updated.getAmount().setScale(2, RoundingMode.HALF_UP));
        existing.setCategory(updated.getCategory());
        existing.setPaymentMethod(updated.getPaymentMethod());
        existing.setDate(updated.getDate());
        return expenseRepository.save(existing);
    }

    @Transactional
    public void deleteExpense(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Expense not found with ID: " + id);
        }
        expenseRepository.deleteById(id);
    }

    public BigDecimal getTotalExpense() {
        BigDecimal total = expenseRepository.sumAll();
        return total == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : total.setScale(2, RoundingMode.HALF_UP);
    }

    public DashboardSummary getDashboardSummary() {
        BigDecimal total = getTotalExpense();
        long count = expenseRepository.count();
        BigDecimal average = count > 0
                ? total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();
        String mostFrequentCategory = "N/A";
        long maxCount = 0;

        for (Object[] row : expenseRepository.aggregateByCategory()) {
            String cat = row[0] == null ? "Uncategorized" : String.valueOf(row[0]);
            BigDecimal sum = row[1] instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(row[1]));
            long catCount = row[2] instanceof Number n ? n.longValue() : 0L;
            categoryTotals.put(cat, sum.setScale(2, RoundingMode.HALF_UP));
            if (catCount > maxCount) {
                maxCount = catCount;
                mostFrequentCategory = cat;
            }
        }

        Map<String, BigDecimal> paymentMethodTotals = new LinkedHashMap<>();
        for (Object[] row : expenseRepository.aggregateByPaymentMethod()) {
            String method = row[0] == null ? "UPI" : String.valueOf(row[0]);
            BigDecimal sum = row[1] instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(row[1]));
            paymentMethodTotals.put(method, sum.setScale(2, RoundingMode.HALF_UP));
        }

        Map<YearMonth, BigDecimal> byYearMonth = new TreeMap<>();
        for (Expense e : expenseRepository.findAllByOrderByDateAscIdAsc()) {
            if (e.getDate() != null && e.getAmount() != null) {
                YearMonth ym = YearMonth.from(e.getDate());
                byYearMonth.merge(ym, e.getAmount(), BigDecimal::add);
            }
        }

        Map<String, BigDecimal> monthlyTotals = new LinkedHashMap<>();
        for (Map.Entry<YearMonth, BigDecimal> entry : byYearMonth.entrySet()) {
            monthlyTotals.put(entry.getKey().format(MONTH_LABEL_FMT), entry.getValue().setScale(2, RoundingMode.HALF_UP));
        }

        Expense mostRecent = expenseRepository.findTopByOrderByDateDescIdDesc();
        Expense highest = expenseRepository.findTopByOrderByAmountDescIdDesc();

        return new DashboardSummary(
                total, average, count, categoryTotals, paymentMethodTotals, monthlyTotals,
                mostRecent, highest, mostFrequentCategory
        );
    }

    public void exportToCSV(PrintWriter writer) {
        exportToCSV(writer, null, null, null, null);
    }

    public void exportToCSV(PrintWriter writer, String keyword, String category, LocalDate from, LocalDate to) {
        List<Expense> expenses = findExpenses(keyword, category, from, to, "date", "desc", 0, 100).getContent();
        writer.println("ID,Description,Amount,Category,PaymentMethod,Date");
        for (Expense e : expenses) {
            writer.printf("%d,%s,%s,%s,%s,%s%n",
                    e.getId() != null ? e.getId() : 0L,
                    csvCell(e.getDescription()),
                    e.getAmount() != null ? e.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00",
                    csvCell(e.getCategory()),
                    csvCell(e.getPaymentMethod()),
                    e.getDate() != null ? e.getDate().toString() : ""
            );
        }
    }

    /**
     * Neutralizes spreadsheet formula injection (CWE-1236) and applies RFC 4180 quoting.
     */
    static String csvCell(String raw) {
        if (raw == null) return "\"\"";
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public record DashboardSummary(
            BigDecimal total,
            BigDecimal average,
            long count,
            Map<String, BigDecimal> categoryTotals,
            Map<String, BigDecimal> paymentMethodTotals,
            Map<String, BigDecimal> monthlyTotals,
            Expense mostRecent,
            Expense highest,
            String mostFrequentCategory
    ) {
    }
}
