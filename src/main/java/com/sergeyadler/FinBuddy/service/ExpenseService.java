package com.sergeyadler.FinBuddy.service;

import com.sergeyadler.FinBuddy.dto.BalanceResponse;
import com.sergeyadler.FinBuddy.dto.ExpenseRequest;
import com.sergeyadler.FinBuddy.dto.ExpenseResponse;
import com.sergeyadler.FinBuddy.dto.MonthlySummaryResponse;
import com.sergeyadler.FinBuddy.model.Expense;
import com.sergeyadler.FinBuddy.model.User;
import com.sergeyadler.FinBuddy.repository.ExpenseRepository;
import com.sergeyadler.FinBuddy.dto.UserTotals;
import com.sergeyadler.FinBuddy.repository.UserRepository;
import com.sergeyadler.FinBuddy.security.CurrentUserProvider;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuthenticationService authService;
    private final UserRepository userRepository;

    public ExpenseResponse add(ExpenseRequest req) {
        User user = currentUserProvider.getCurrentUserOrThrow();

        // Если тип не пришёл — определяем по знаку суммы
        Expense.TransactionType type = req.type() != null
                ? req.type()
                : (req.amount().signum() >= 0
                ? Expense.TransactionType.INCOME
                : Expense.TransactionType.EXPENSE);

        Expense e = Expense.builder()
                .amount(req.amount())
                .category(req.category())
                .note(req.note())
                .date(req.date())
                .type(type)
                .userId(user.getId())
                .build();

        e = expenseRepository.save(e);
        return toResponse(e);
    }

    /**
     * Фильтры:
     * - from/to — по дате
     * - type — INCOME/EXPENSE (опционально)
     * - category — строка (опционально, регистр игнорируем, сравнение exact)
     */
    public Page<ExpenseResponse> list(
            LocalDate from,
            LocalDate to,
            Expense.TransactionType type,
            String category,
            Pageable pageable
    ) {
        User user = currentUserProvider.getCurrentUserOrThrow();

        // Базовый выбор по датам
        List<Expense> base = (from != null && to != null)
                ? expenseRepository.findByUserIdAndDateBetween(user.getId(), from, to)
                : expenseRepository.findByUserId(user.getId(), Pageable.unpaged()).getContent();

        // Нормализуем фильтры
        String categoryNorm = normalize(category);

        // Применяем доп. фильтры по type и category
        List<Expense> filtered = base.stream()
                .filter(e -> type == null || e.getType() == type)
                .filter(e -> categoryNorm == null || normalize(e.getCategory()).equals(categoryNorm))
                .sorted(Comparator.comparing(Expense::getDate).reversed()
                        .thenComparing(Expense::getId).reversed())
                .toList();

        // Ручная пагинация, т.к. мы фильтруем в памяти
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<ExpenseResponse> content = start >= filtered.size()
                ? List.of()
                : filtered.subList(start, end).stream().map(this::toResponse).toList();

        return new PageImpl<>(content, pageable, filtered.size());
    }

    public ExpenseResponse update(Long id, ExpenseRequest req) {
        User user = currentUserProvider.getCurrentUserOrThrow();

        Expense e = expenseRepository.findById(id)
                .filter(x -> Objects.equals(x.getUserId(), user.getId()))
                .orElseThrow(() -> new NoSuchElementException("Expense not found"));

        // Тип тоже можем определить, если не передали явно
        Expense.TransactionType type = req.type() != null
                ? req.type()
                : (req.amount().signum() >= 0
                ? Expense.TransactionType.INCOME
                : Expense.TransactionType.EXPENSE);

        e.setAmount(req.amount());
        e.setCategory(req.category());
        e.setNote(req.note());
        e.setDate(req.date());
        e.setType(type);

        return toResponse(expenseRepository.save(e));
    }

    public void delete(Long id) {
        User user = currentUserProvider.getCurrentUserOrThrow();

        Expense e = expenseRepository.findById(id)
                .filter(x -> Objects.equals(x.getUserId(), user.getId()))
                .orElseThrow(() -> new NoSuchElementException("Expense not found"));

        expenseRepository.delete(e);
    }

    public List<MonthlySummaryResponse> summaryByYear(int year) {
        User user = currentUserProvider.getCurrentUserOrThrow();
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to   = LocalDate.of(year, 12, 31);

        List<Expense> list = expenseRepository.findByUserIdAndDateBetween(user.getId(), from, to);

        Map<YearMonth, List<Expense>> grouped = list.stream()
                .collect(Collectors.groupingBy(e -> YearMonth.from(e.getDate())));

        List<MonthlySummaryResponse> out = new ArrayList<>();
        for (Map.Entry<YearMonth, List<Expense>> entry : grouped.entrySet()) {
            YearMonth month = entry.getKey();
            List<Expense> items = entry.getValue();

            BigDecimal income = items.stream()
                    .filter(e -> e.getType() == Expense.TransactionType.INCOME)
                    .map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal expense = items.stream()
                    .filter(e -> e.getType() == Expense.TransactionType.EXPENSE)
                    .map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal balance = income.subtract(expense);

            Map<String, BigDecimal> categoryTotals = items.stream()
                    .filter(e -> e.getType() == Expense.TransactionType.EXPENSE)
                    .collect(Collectors.groupingBy(Expense::getCategory,
                            Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)));

            Map<String, BigDecimal> top3 = categoryTotals.entrySet().stream()
                    .sorted((a,b) -> b.getValue().compareTo(a.getValue()))
                    .limit(3)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                            (a,b) -> a, LinkedHashMap::new));

            out.add(new MonthlySummaryResponse(month, income, expense, balance, top3));
        }

        out.sort(Comparator.comparing(MonthlySummaryResponse::month));
        return out;
    }

    @Transactional
    public ExpenseResponse getByIdForCurrentUser(Long id) {
        Long userId = currentUserProvider.getCurrentUserOrThrow().getId();

        Expense expense = expenseRepository.findById(id)
                .filter(e -> Objects.equals(e.getUserId(), userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));

        return toResponse(expense);
    }

    public BalanceResponse getUserBalance() {
        Long userId = getCurrentUserId();

        UserTotals totals = expenseRepository.getUserTotals(userId);
        BigDecimal income  = totals != null && totals.getTotalIncome()  != null ? totals.getTotalIncome()  : BigDecimal.ZERO;
        BigDecimal expense = totals != null && totals.getTotalExpense() != null ? totals.getTotalExpense() : BigDecimal.ZERO;

        BigDecimal balance = income.subtract(expense);
        return new BalanceResponse(income, expense, balance);
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String name = auth.getName();

        User user = userRepository.findByUsernameIgnoreCase(name)
                .orElseGet(() -> userRepository.findByEmailIgnoreCase(name)
                        .orElseThrow(() -> new IllegalStateException("User not found: " + name)));

        return user.getId();
    }

    private ExpenseResponse toResponse(Expense e) {
        return new ExpenseResponse(
                e.getId(), e.getAmount(), e.getCategory(), e.getNote(), e.getDate(), e.getType()
        );
    }

    private String normalize(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t.toLowerCase();
    }
}
