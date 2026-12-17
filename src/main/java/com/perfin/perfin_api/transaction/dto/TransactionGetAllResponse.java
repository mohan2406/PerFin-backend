package com.perfin.perfin_api.transaction.dto;

import java.util.List;

public record TransactionGetAllResponse(
        List<TransactionGetResponse> transactions,
        Integer page,
        Integer size,
        Long totalElements,
        Long totalPages
) {}
