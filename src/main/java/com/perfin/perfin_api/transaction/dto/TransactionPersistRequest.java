package com.perfin.perfin_api.transaction.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
public class TransactionPersistRequest {
    @NotNull
    private UUID typeId;

    @NotNull
    private UUID categoryId;

    @NotNull
    @Positive
    private BigDecimal amount;

    @Pattern(regexp = ".*\\S.*", message = "Description must not be only whitespace")
    @Size(max = 500)
    private String description;

    @NotNull
    @PastOrPresent(message = "Transaction date cannot be in the future")
    private LocalDate transactionDate;
}
