package com.perfin.perfin_api.transaction;

import com.perfin.perfin_api.category.CategoryService;
import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.transaction.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService")
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private TransactionService transactionService;

    private final UUID userId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();

    private TransactionPersistRequest validPersistRequest() {
        return new TransactionPersistRequest(
                typeId,
                categoryId,
                new BigDecimal("125.50"),
                "Grocery shopping",
                LocalDate.of(2026, 12, 1)
        );
    }

    @Nested
    @DisplayName("createTransaction")
    class CreateTransaction {

        @Test
        @DisplayName("should create transaction when type and category are valid")
        void should_createTransaction_when_typeAndCategoryValid() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(false);
            when(categoryService.isInvalidTransactionCategory(typeId, categoryId)).thenReturn(false);

            TransactionPersistResponse response = transactionService.createTransaction(userId, req);

            assertThat(response.message()).isEqualTo("New transaction created");
            verify(transactionRepository).createTransaction(userId, req);
        }

        @Test
        @DisplayName("should throw ResourceConflictException when transaction type is invalid")
        void should_throwConflict_when_typeInvalid() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(true);

            assertThatThrownBy(() -> transactionService.createTransaction(userId, req))
                    .isInstanceOf(ResourceConflictException.class)
                    .hasMessage("Invalid transaction type or category");

            verifyNoInteractions(transactionRepository);
        }

        @Test
        @DisplayName("should throw ResourceConflictException when category does not match type")
        void should_throwConflict_when_categoryInvalid() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(false);
            when(categoryService.isInvalidTransactionCategory(typeId, categoryId)).thenReturn(true);

            assertThatThrownBy(() -> transactionService.createTransaction(userId, req))
                    .isInstanceOf(ResourceConflictException.class)
                    .hasMessage("Invalid transaction type or category");

            verifyNoInteractions(transactionRepository);
        }
    }

    @Nested
    @DisplayName("updateTransaction")
    class UpdateTransaction {

        @Test
        @DisplayName("should update transaction when valid and row exists")
        void should_updateTransaction_when_validAndExists() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(false);
            when(categoryService.isInvalidTransactionCategory(typeId, categoryId)).thenReturn(false);
            when(transactionRepository.updateTransaction(userId, transactionId, req)).thenReturn(1);

            TransactionPersistResponse response = transactionService.updateTransaction(userId, transactionId, req);

            assertThat(response.message()).isEqualTo("Transaction updated successfully");
        }

        @Test
        @DisplayName("should throw ResourceConflictException when type or category is invalid")
        void should_throwConflict_when_typeOrCategoryInvalid() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(true);

            assertThatThrownBy(() -> transactionService.updateTransaction(userId, transactionId, req))
                    .isInstanceOf(ResourceConflictException.class)
                    .hasMessage("Invalid transaction type or category");

            verifyNoInteractions(transactionRepository);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no rows updated")
        void should_throwNotFound_when_noRowsUpdated() {
            TransactionPersistRequest req = validPersistRequest();
            when(categoryService.isInvalidTransactionType(typeId)).thenReturn(false);
            when(categoryService.isInvalidTransactionCategory(typeId, categoryId)).thenReturn(false);
            when(transactionRepository.updateTransaction(userId, transactionId, req)).thenReturn(0);

            assertThatThrownBy(() -> transactionService.updateTransaction(userId, transactionId, req))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Transaction not found");
        }
    }

    @Nested
    @DisplayName("deleteTransaction")
    class DeleteTransaction {

        @Test
        @DisplayName("should delete transaction when row exists")
        void should_deleteTransaction_when_rowExists() {
            when(transactionRepository.deleteTransaction(userId, transactionId)).thenReturn(1);

            TransactionPersistResponse response = transactionService.deleteTransaction(userId, transactionId);

            assertThat(response.message()).isEqualTo("Transaction deleted successfully");
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no rows deleted")
        void should_throwNotFound_when_noRowsDeleted() {
            when(transactionRepository.deleteTransaction(userId, transactionId)).thenReturn(0);

            assertThatThrownBy(() -> transactionService.deleteTransaction(userId, transactionId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Transaction not found");
        }
    }

    @Nested
    @DisplayName("getTransaction")
    class GetTransaction {

        @Test
        @DisplayName("should return transaction when found")
        void should_returnTransaction_when_found() {
            TransactionGetResponse expected = new TransactionGetResponse(
                    transactionId,
                    new BigDecimal("45.00"),
                    "Lunch",
                    LocalDate.of(2026, 12, 1),
                    new CategoryGetResponse(categoryId, "Food", new TransactionTypeResponse(typeId, "EXPENSE"))
            );
            when(transactionRepository.findTransactionById(userId, transactionId)).thenReturn(Optional.of(expected));

            TransactionGetResponse actual = transactionService.getTransaction(userId, transactionId);

            assertThat(actual).isEqualTo(expected);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when transaction missing")
        void should_throwNotFound_when_transactionMissing() {
            when(transactionRepository.findTransactionById(userId, transactionId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transactionService.getTransaction(userId, transactionId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Transaction not found");
        }
    }

    @Nested
    @DisplayName("getAllTransaction")
    class GetAllTransaction {

        @Test
        @DisplayName("should return paginated response and compute ceil totalPages")
        void should_returnPaginatedTransactions_when_validQuery() {
            TransactionGetQueryRequest query = new TransactionGetQueryRequest(
                    Optional.of(LocalDate.of(2026, 12, 1)),
                    Optional.of(LocalDate.of(2026, 12, 1)),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.of("transactionDate"),
                    Optional.of("DESC"),
                    1,
                    10
            );
            List<TransactionGetResponse> items = List.of(
                    new TransactionGetResponse(
                            transactionId,
                            new BigDecimal("10.00"),
                            "Coffee",
                            LocalDate.of(2026, 12, 1),
                            new CategoryGetResponse(categoryId, "Food", new TransactionTypeResponse(typeId, "EXPENSE"))
                    )
            );
            when(transactionRepository.findAllTransaction(userId, query)).thenReturn(items);
            when(transactionRepository.countAllTransactionOfUser(userId, query)).thenReturn(21L);

            TransactionGetAllResponse response = transactionService.getAllTransaction(userId, query);

            assertThat(response.transactions()).isEqualTo(items);
            assertThat(response.page()).isEqualTo(1);
            assertThat(response.size()).isEqualTo(10);
            assertThat(response.totalElements()).isEqualTo(21L);
            assertThat(response.totalPages()).isEqualTo(3L);
        }

        @Test
        @DisplayName("should return zero totalPages when no transactions exist")
        void should_returnZeroPages_when_noTransactions() {
            TransactionGetQueryRequest query = new TransactionGetQueryRequest(
                    Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty(), 1, 10
            );
            when(transactionRepository.findAllTransaction(userId, query)).thenReturn(List.of());
            when(transactionRepository.countAllTransactionOfUser(userId, query)).thenReturn(0L);

            TransactionGetAllResponse response = transactionService.getAllTransaction(userId, query);

            assertThat(response.transactions()).isEmpty();
            assertThat(response.totalElements()).isZero();
            assertThat(response.totalPages()).isZero();
        }

        @Test
        @DisplayName("should throw InvalidRequestException when from date is after to date")
        void should_throwInvalidRequest_when_fromAfterTo() {
            TransactionGetQueryRequest query = new TransactionGetQueryRequest(
                    Optional.of(LocalDate.of(2026, 12, 10)),
                    Optional.of(LocalDate.of(2026, 12, 1)),
                    Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                    1, 10
            );

            assertThatThrownBy(() -> transactionService.getAllTransaction(userId, query))
                    .isInstanceOf(InvalidRequestException.class)
                    .hasMessage("Start date cannot be after end date");

            verifyNoInteractions(transactionRepository);
        }
    }

    @Nested
    @DisplayName("getTransactionSummary")
    class GetTransactionSummary {

        @Test
        @DisplayName("should compute balance and include expense breakdown")
        void should_returnSummaryWithBalance_when_valid() {
            TransactionSummaryQueryRequest query = new TransactionSummaryQueryRequest(
                    Optional.of(LocalDate.of(2026, 12, 1)),
                    Optional.of(LocalDate.of(2026, 12, 31))
            );
            IncomeExpenseDto totals = new IncomeExpenseDto(new BigDecimal("5000.00"), new BigDecimal("1750.25"));
            List<ExpenseCategorySummary> breakdown = List.of(
                    new ExpenseCategorySummary(categoryId, "Rent", new BigDecimal("1750.25"), new BigDecimal("100.00"))
            );

            when(transactionRepository.calculateIncomeExpense(userId, query)).thenReturn(Optional.of(totals));
            when(transactionRepository.calculateExpenseBreakdownByCategory(userId, query)).thenReturn(breakdown);

            TransactionSummaryResponse response = transactionService.getTransactionSummary(userId, query);

            assertThat(response.totalIncome()).isEqualByComparingTo("5000.00");
            assertThat(response.totalExpense()).isEqualByComparingTo("1750.25");
            assertThat(response.balance()).isEqualByComparingTo("3249.75");
            assertThat(response.expenseBreakdown()).isEqualTo(breakdown);
        }

        @Test
        @DisplayName("should throw InvalidRequestException when from date is after to date")
        void should_throwInvalidRequest_when_fromAfterTo() {
            TransactionSummaryQueryRequest query = new TransactionSummaryQueryRequest(
                    Optional.of(LocalDate.of(2026, 12, 15)),
                    Optional.of(LocalDate.of(2026, 12, 1))
            );

            assertThatThrownBy(() -> transactionService.getTransactionSummary(userId, query))
                    .isInstanceOf(InvalidRequestException.class)
                    .hasMessage("Start date cannot be after end date");

            verifyNoInteractions(transactionRepository);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when repository returns empty summary")
        void should_throwNotFound_when_summaryMissing() {
            TransactionSummaryQueryRequest query = new TransactionSummaryQueryRequest(Optional.empty(), Optional.empty());
            when(transactionRepository.calculateIncomeExpense(userId, query)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transactionService.getTransactionSummary(userId, query))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Transaction not found");

            verify(transactionRepository, never()).calculateExpenseBreakdownByCategory(any(), any());
        }
    }
}
