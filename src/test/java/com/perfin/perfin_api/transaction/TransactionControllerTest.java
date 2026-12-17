package com.perfin.perfin_api.transaction;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import com.perfin.perfin_api.config.SecurityConfig;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.exception_handler.GlobalExceptionHandler;
import com.perfin.perfin_api.security.JwtAuthenticationEntryPoint;
import com.perfin.perfin_api.security.JwtAuthenticationFilter;
import com.perfin.perfin_api.security.JwtService;
import com.perfin.perfin_api.transaction.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
@DisplayName("TransactionController")
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private JwtService jwtService;

    private final UUID userId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();

    private TransactionPersistRequest validPersistRequest() {
        return new TransactionPersistRequest(
                typeId,
                categoryId,
                new BigDecimal("99.50"),
                "Dinner",
                LocalDate.of(2026, 12, 1)
        );
    }

    private TransactionGetResponse sampleTransactionGetResponse() {
        return new TransactionGetResponse(
                transactionId,
                new BigDecimal("99.50"),
                "Dinner",
                LocalDate.of(2026, 12, 1),
                new CategoryGetResponse(categoryId, "Food", new TransactionTypeResponse(typeId, "EXPENSE"))
        );
    }

    @Nested
    @DisplayName("GET /api/v1/users/me/transactions")
    class GetAllTransactions {

        @Test
        @DisplayName("should return 401 when unauthenticated")
        void should_return401_when_unauthenticated() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/transactions")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("should return 200 OK with paginated transactions")
        void should_return200_when_validQuery() throws Exception {
            TransactionGetAllResponse response = new TransactionGetAllResponse(
                    List.of(sampleTransactionGetResponse()),
                    1,
                    10,
                    1L,
                    1L
            );
            when(transactionService.getAllTransaction(eq(userId), any(TransactionGetQueryRequest.class)))
                    .thenReturn(response);

            mockMvc.perform(get("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .param("from", "2026-12-01")
                            .param("to", "2026-12-10")
                            .param("sortBy", "transactionDate")
                            .param("direction", "DESC")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.transactions[0].transactionId").value(transactionId.toString()));
        }

        @Test
        @DisplayName("should return 400 Bad Request when pagination params are invalid")
        void should_return400_when_paginationInvalid() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .param("page", "0")
                            .param("size", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("should return 400 Bad Request when date range is invalid")
        void should_return400_when_dateRangeInvalid() throws Exception {
            when(transactionService.getAllTransaction(eq(userId), any(TransactionGetQueryRequest.class)))
                    .thenThrow(new InvalidRequestException("Start date cannot be after end date"));

            mockMvc.perform(get("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .param("from", "2026-12-10")
                            .param("to", "2026-12-01")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Start date cannot be after end date"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/users/me/transactions")
    class CreateTransaction {

        @Test
        @DisplayName("should return 200 OK when transaction is created")
        void should_return200_when_validRequest() throws Exception {
            when(transactionService.createTransaction(eq(userId), any(TransactionPersistRequest.class)))
                    .thenReturn(new TransactionPersistResponse("New transaction created"));

            mockMvc.perform(post("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validPersistRequest())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("New transaction created"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when amount is negative or date is in the future")
        void should_return400_when_validationFails() throws Exception {
            TransactionPersistRequest invalid = new TransactionPersistRequest(
                    typeId,
                    categoryId,
                    new BigDecimal("-5.00"),
                    "Dinner",
                    LocalDate.now().plusDays(5)
            );

            mockMvc.perform(post("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("should return 409 Conflict when type or category is invalid")
        void should_return409_when_typeOrCategoryInvalid() throws Exception {
            when(transactionService.createTransaction(eq(userId), any(TransactionPersistRequest.class)))
                    .thenThrow(new ResourceConflictException("Invalid transaction type or category"));

            mockMvc.perform(post("/api/v1/users/me/transactions")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validPersistRequest())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Invalid transaction type or category"));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/users/me/transactions/{transactionId}")
    class GetTransaction {

        @Test
        @DisplayName("should return 200 OK when transaction exists")
        void should_return200_when_found() throws Exception {
            when(transactionService.getTransaction(userId, transactionId)).thenReturn(sampleTransactionGetResponse());

            mockMvc.perform(get("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
                    .andExpect(jsonPath("$.amount").value(99.50))
                    .andExpect(jsonPath("$.category.categoryName").value("Food"));
        }

        @Test
        @DisplayName("should return 404 Not Found when transaction is missing")
        void should_return404_when_notFound() throws Exception {
            when(transactionService.getTransaction(userId, transactionId))
                    .thenThrow(new ResourceNotFoundException("Transaction not found"));

            mockMvc.perform(get("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Transaction not found"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when transactionId is not a valid UUID")
        void should_return400_when_invalidUuidPathVar() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/transactions/{transactionId}", "not-a-uuid")
                            .with(user(userId.toString())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/users/me/transactions/{transactionId}")
    class UpdateTransaction {

        @Test
        @DisplayName("should return 200 OK when transaction is updated")
        void should_return200_when_updated() throws Exception {
            when(transactionService.updateTransaction(eq(userId), eq(transactionId), any(TransactionPersistRequest.class)))
                    .thenReturn(new TransactionPersistResponse("Transaction updated successfully"));

            mockMvc.perform(put("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validPersistRequest())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Transaction updated successfully"));
        }

        @Test
        @DisplayName("should return 404 Not Found when transaction to update does not exist")
        void should_return404_when_notFound() throws Exception {
            when(transactionService.updateTransaction(eq(userId), eq(transactionId), any(TransactionPersistRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Transaction not found"));

            mockMvc.perform(put("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validPersistRequest())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Transaction not found"));
        }

        @Test
        @DisplayName("should return 409 Conflict when type or category is invalid")
        void should_return409_when_typeOrCategoryInvalid() throws Exception {
            when(transactionService.updateTransaction(eq(userId), eq(transactionId), any(TransactionPersistRequest.class)))
                    .thenThrow(new ResourceConflictException("Invalid transaction type or category"));

            mockMvc.perform(put("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validPersistRequest())))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/users/me/transactions/{transactionId}")
    class DeleteTransaction {

        @Test
        @DisplayName("should return 200 OK when transaction is deleted")
        void should_return200_when_deleted() throws Exception {
            when(transactionService.deleteTransaction(userId, transactionId))
                    .thenReturn(new TransactionPersistResponse("Transaction deleted successfully"));

            mockMvc.perform(delete("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Transaction deleted successfully"));
        }

        @Test
        @DisplayName("should return 404 Not Found when transaction to delete does not exist")
        void should_return404_when_notFound() throws Exception {
            when(transactionService.deleteTransaction(userId, transactionId))
                    .thenThrow(new ResourceNotFoundException("Transaction not found"));

            mockMvc.perform(delete("/api/v1/users/me/transactions/{transactionId}", transactionId)
                            .with(user(userId.toString())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Transaction not found"));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/users/me/transactions/summary")
    class GetTransactionSummary {

        @Test
        @DisplayName("should return 200 OK with summary and expense breakdown")
        void should_return200_when_summaryFound() throws Exception {
            TransactionSummaryResponse summary = new TransactionSummaryResponse(
                    new BigDecimal("4000.00"),
                    new BigDecimal("1200.00"),
                    new BigDecimal("2800.00"),
                    List.of(new ExpenseCategorySummary(
                            categoryId,
                            "Food",
                            new BigDecimal("1200.00"),
                            new BigDecimal("100.00")
                    ))
            );
            when(transactionService.getTransactionSummary(eq(userId), any(TransactionSummaryQueryRequest.class)))
                    .thenReturn(summary);

            mockMvc.perform(get("/api/v1/users/me/transactions/summary")
                            .with(user(userId.toString()))
                            .param("from", "2026-12-01")
                            .param("to", "2026-12-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalIncome").value(4000.00))
                    .andExpect(jsonPath("$.totalExpense").value(1200.00))
                    .andExpect(jsonPath("$.balance").value(2800.00))
                    .andExpect(jsonPath("$.expenseBreakdown[0].categoryName").value("Food"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when date range is invalid")
        void should_return400_when_dateRangeInvalid() throws Exception {
            when(transactionService.getTransactionSummary(eq(userId), any(TransactionSummaryQueryRequest.class)))
                    .thenThrow(new InvalidRequestException("Start date cannot be after end date"));

            mockMvc.perform(get("/api/v1/users/me/transactions/summary")
                            .with(user(userId.toString()))
                            .param("from", "2026-12-31")
                            .param("to", "2026-12-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Start date cannot be after end date"));
        }

        @Test
        @DisplayName("should return 404 Not Found when summary has no data")
        void should_return404_when_summaryNotFound() throws Exception {
            when(transactionService.getTransactionSummary(eq(userId), any(TransactionSummaryQueryRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Transaction not found"));

            mockMvc.perform(get("/api/v1/users/me/transactions/summary")
                            .with(user(userId.toString())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Transaction not found"));
        }
    }
}
