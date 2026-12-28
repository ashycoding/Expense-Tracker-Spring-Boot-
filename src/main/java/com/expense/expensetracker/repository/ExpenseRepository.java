package com.expense.expensetracker.repository;

import com.expense.expensetracker.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    @Query("""
            SELECT e FROM Expense e
            WHERE (:keyword IS NULL OR :keyword = '' OR
                   LOWER(e.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(e.category) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(COALESCE(e.paymentMethod, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:from IS NULL OR e.date >= :from)
              AND (:to IS NULL OR e.date <= :to)
            """)
    Page<Expense> searchAndFilter(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            Pageable pageable
    );

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0) FROM Expense e
            WHERE (:keyword IS NULL OR :keyword = '' OR
                   LOWER(e.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(e.category) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(COALESCE(e.paymentMethod, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:from IS NULL OR e.date >= :from)
              AND (:to IS NULL OR e.date <= :to)
            """)
    BigDecimal sumFiltered(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0) FROM Expense e
            WHERE e.date >= :from AND e.date <= :to
            """)
    BigDecimal sumBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            SELECT e.category, COALESCE(SUM(e.amount), 0) FROM Expense e
            WHERE e.date >= :from AND e.date <= :to
            GROUP BY e.category
            """)
    List<Object[]> aggregateByCategoryBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e")
    BigDecimal sumAll();

    @Query("SELECT e.category, SUM(e.amount), COUNT(e) FROM Expense e GROUP BY e.category ORDER BY SUM(e.amount) DESC")
    List<Object[]> aggregateByCategory();

    @Query("SELECT COALESCE(e.paymentMethod, 'UPI'), SUM(e.amount) FROM Expense e GROUP BY COALESCE(e.paymentMethod, 'UPI') ORDER BY SUM(e.amount) DESC")
    List<Object[]> aggregateByPaymentMethod();

    List<Expense> findAllByOrderByDateAscIdAsc();

    Expense findTopByOrderByDateDescIdDesc();

    Expense findTopByOrderByAmountDescIdDesc();
}
