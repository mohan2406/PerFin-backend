package com.perfin.perfin_api.category.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
public class CategoryPostRequest {
    @NotNull
    private UUID transactionTypeId;

    @NotBlank
    @Size(min = 1, max = 100)
    private String categoryName;
}
