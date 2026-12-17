package com.perfin.perfin_api.transaction;

import com.perfin.perfin_api.category.CategoryService;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.transaction.dto.*;
import lombok.AllArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;

    @Transactional
    public TransactionPersistResponse createTransaction(@NonNull UUID appUserId, @NonNull TransactionPersistRequest transactionPersistRequest) {
        if (
                categoryService.isInvalidTransactionType(transactionPersistRequest.getTypeId()) ||
                        categoryService.isInvalidTransactionCategory(
                                transactionPersistRequest.getTypeId(),
                                transactionPersistRequest.getCategoryId()
                        )
        ) {
            throw new ResourceConflictException("Invalid transaction type or category");
        }

        transactionRepository.createTransaction(appUserId, transactionPersistRequest);
        return new TransactionPersistResponse("New transaction created");
    }

    @Transactional
    public TransactionPersistResponse updateTransaction(
            @NonNull UUID appUserId,
            @NonNull UUID transactionId,
            @NonNull TransactionPersistRequest transactionPersistRequest
    ) {
        if (
                categoryService.isInvalidTransactionType(transactionPersistRequest.getTypeId()) ||
                        categoryService.isInvalidTransactionCategory(
                                transactionPersistRequest.getTypeId(),
                                transactionPersistRequest.getCategoryId()
                        )
        ) {
            throw new ResourceConflictException("Invalid transaction type or category");
        }

        int rowUpdated = transactionRepository.updateTransaction(appUserId, transactionId, transactionPersistRequest);

        if (rowUpdated == 0) {
            throw new ResourceNotFoundException("Transaction not found");
        }

        return new TransactionPersistResponse("Transaction updated successfully");
    }

    @Transactional
    public TransactionPersistResponse deleteTransaction(@NonNull UUID appUserId, @NonNull UUID transactionId) {
        int rowsDeleted = transactionRepository.deleteTransaction(appUserId, transactionId);

        if (rowsDeleted == 0) {
            throw  new ResourceNotFoundException("Transaction not found");
        }

        return new TransactionPersistResponse("Transaction deleted successfully");
    }

    public TransactionGetResponse getTransaction(@NonNull UUID appUserId, @NonNull UUID transactionID) {
        Optional<TransactionGetResponse> transaction = transactionRepository.findTransactionById(appUserId, transactionID);
        if (transaction.isEmpty()) {
            throw new ResourceNotFoundException("Transaction not found");
        }

        return transaction.get();
    }

    private boolean validateDateRange(Optional<LocalDate> from, Optional<LocalDate> to) {
        return from.isPresent() &&
                to.isPresent() &&
                from.get().isAfter(to.get());
    }

    public TransactionGetAllResponse getAllTransaction(
            @NonNull UUID appUserId,
            @NonNull TransactionGetQueryRequest transactionGetQueryRequest
    ) {
        // Validate date range
        if (
                validateDateRange(
                        transactionGetQueryRequest.from(),
                        transactionGetQueryRequest.to()
                )
        ) {
            throw new InvalidRequestException("Start date cannot be after end date");
        }

        List<TransactionGetResponse> transactions = transactionRepository.findAllTransaction(
                appUserId,
                transactionGetQueryRequest
        );

        Long totalElements = transactionRepository.countAllTransactionOfUser(
                appUserId,
                transactionGetQueryRequest
        );

        Long totalPages = Math.ceilDiv(totalElements, transactionGetQueryRequest.size());

        return new TransactionGetAllResponse(
                transactions,
                transactionGetQueryRequest.page(),
                transactionGetQueryRequest.size(),
                totalElements,
                totalPages
        );
    }

    public TransactionSummaryResponse getTransactionSummary(
            @NonNull UUID appUserId,
            @NonNull TransactionSummaryQueryRequest transactionSummaryQueryRequest
    ) {
        // Validate date range
        if (
                validateDateRange(
                        transactionSummaryQueryRequest.from(),
                        transactionSummaryQueryRequest.to()
                )
        ) {
            throw new InvalidRequestException("Start date cannot be after end date");
        }

        Optional<IncomeExpenseDto> optionalIncomeExpenseDto = transactionRepository.calculateIncomeExpense(
                appUserId,
                transactionSummaryQueryRequest
        );

        if (optionalIncomeExpenseDto.isEmpty()) {
            throw new ResourceNotFoundException("Transaction not found");
        }

        IncomeExpenseDto incomeExpenseDto = optionalIncomeExpenseDto.get();

        List<ExpenseCategorySummary> expenseCategorySummary = transactionRepository.calculateExpenseBreakdownByCategory(
                appUserId,
                transactionSummaryQueryRequest
        );

        BigDecimal income = incomeExpenseDto.income();
        BigDecimal expense = incomeExpenseDto.expense();

        BigDecimal balance = income.subtract(expense);

        return new TransactionSummaryResponse(
                income,
                expense,
                balance,
                expenseCategorySummary
        );
    }
}
