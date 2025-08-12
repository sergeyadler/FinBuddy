package com.sergeyadler.FinBuddy.repository;

import com.sergeyadler.FinBuddy.dto.UserTotals;
import com.sergeyadler.FinBuddy.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    Page<Expense> findByUserId(Long userId, Pageable pageable);
    List<Expense> findByUserIdAndDateBetween(Long userId, LocalDate from, LocalDate to);

    @Query("""
      SELECT e FROM Expense e
      WHERE e.userId = :userId
        AND (:from IS NULL OR e.date >= :from)
        AND (:to   IS NULL OR e.date <= :to)
        AND (:type IS NULL OR e.type = :type)
        AND (:category IS NULL OR LOWER(e.category) LIKE LOWER(CONCAT('%', :category, '%')))
      """)
    Page<Expense> search(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("type") Expense.TransactionType type,
            @Param("category") String category,
            Pageable pageable
    );




    @Query("""
    SELECT 
        SUM(CASE WHEN e.type = 'INCOME' THEN e.amount ELSE 0 END) AS totalIncome,
        SUM(CASE WHEN e.type = 'EXPENSE' THEN e.amount ELSE 0 END) AS totalExpense
    FROM Expense e
    WHERE e.userId = :userId
""")
    UserTotals getUserTotals(@Param("userId") Long userId);

    Page<Expense> findByUserIdAndType(Long userId, Expense.TransactionType type, Pageable pageable);

    List<Expense> findByUserIdAndTypeAndDateBetween(
            Long userId,
            Expense.TransactionType type,
            LocalDate from,
            LocalDate to
    );



}
