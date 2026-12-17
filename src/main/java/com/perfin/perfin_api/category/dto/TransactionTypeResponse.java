package com.perfin.perfin_api.category.dto;

import java.util.UUID;

public record TransactionTypeResponse(
   UUID typeId,
   String typeName
) {}
