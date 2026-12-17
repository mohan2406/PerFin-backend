package com.perfin.perfin_api.transaction;

import com.perfin.perfin_api.transaction.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/transactions")
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public ResponseEntity<TransactionGetAllResponse> getAllTransaction(
            Authentication authentication,
            @Valid @ModelAttribute TransactionGetQueryRequest transactionGetQueryRequest
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.getAllTransaction(appUserId, transactionGetQueryRequest));
    }

    @PostMapping
    public ResponseEntity<TransactionPersistResponse> createTransaction(
            Authentication authentication,
            @Valid @RequestBody TransactionPersistRequest transactionPersistRequest
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.createTransaction(appUserId, transactionPersistRequest));
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionGetResponse> getTransaction(
            Authentication authentication,
            @PathVariable UUID transactionId
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.getTransaction(appUserId, transactionId));
    }

    @PutMapping("/{transactionId}")
    public ResponseEntity<TransactionPersistResponse> updateTransaction(
            Authentication authentication,
            @PathVariable UUID transactionId,
            @Valid @RequestBody TransactionPersistRequest transactionPersistRequest
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.updateTransaction(
                        appUserId,
                        transactionId,
                        transactionPersistRequest
                ));
    }

    @DeleteMapping("/{transactionId}")
    public ResponseEntity<TransactionPersistResponse> deleteTransaction(
            Authentication authentication,
            @PathVariable UUID transactionId
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.deleteTransaction(appUserId, transactionId));
    }

    @GetMapping("/summary")
    public ResponseEntity<TransactionSummaryResponse> getTransactionSummary(
            Authentication authentication,
            @Valid @ModelAttribute TransactionSummaryQueryRequest transactionSummaryQueryRequest
    ) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(transactionService.getTransactionSummary(
                        appUserId,
                        transactionSummaryQueryRequest
                ));
    }
}