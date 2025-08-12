package com.sergeyadler.FinBuddy.controller;

import com.sergeyadler.FinBuddy.dto.BalanceResponse;
import com.sergeyadler.FinBuddy.dto.ExpenseRequest;
import com.sergeyadler.FinBuddy.dto.ExpenseResponse;
import com.sergeyadler.FinBuddy.dto.MonthlySummaryResponse;
import com.sergeyadler.FinBuddy.model.Expense;
import com.sergeyadler.FinBuddy.security.CurrentUserProvider;
import com.sergeyadler.FinBuddy.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse add(@RequestBody @Valid ExpenseRequest request) {
        return expenseService.add(request);
    }

    @GetMapping
    public Page<ExpenseResponse> list(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) Expense.TransactionType type, // <-- NEW
            @RequestParam(required = false) String category,              // <-- NEW
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "date,DESC") String sort
    ) {
        String[] s = sort.split(",");
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(s[1]), s[0]));
        return expenseService.list(from, to, type, category, pageable);
    }


    @PutMapping("/{id}")
    public ExpenseResponse update(@PathVariable Long id, @RequestBody @Valid ExpenseRequest request) {
        return expenseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        expenseService.delete(id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExpenseResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(expenseService.getByIdForCurrentUser(id));
    }
    @GetMapping("/summary/monthly")
    public List<MonthlySummaryResponse> monthly(@RequestParam int year) {
        return expenseService.summaryByYear(year);
    }



    @GetMapping("/balance")
    public BalanceResponse  getBalance() {
        Long userId = currentUserProvider.getCurrentUserOrThrow().getId();
        return expenseService.getUserBalance();
    }
    @PostMapping("/income")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse addIncome(@RequestBody @Valid ExpenseRequest request) {
        ExpenseRequest incomeRequest = new ExpenseRequest(
                request.amount(),
                request.category(),
                request.note(),
                request.date(),
                Expense.TransactionType.INCOME
        );
        return expenseService.add(incomeRequest);
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse addExpense(@RequestBody @Valid ExpenseRequest request) {
        ExpenseRequest expenseRequest = new ExpenseRequest(
                request.amount(),
                request.category(),
                request.note(),
                request.date(),
                Expense.TransactionType.EXPENSE
        );
        return expenseService.add(expenseRequest);
    }




}
