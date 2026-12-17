package com.perfin.perfin_api.category.dto;

import java.util.UUID;

public record CategoryGetResponse(
        UUID categoryId,
        String categoryName,
        TransactionTypeResponse type
) {}