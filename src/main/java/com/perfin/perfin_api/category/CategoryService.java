package com.perfin.perfin_api.category;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.category.dto.CategoryPostResponse;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public CategoryPostResponse createCategoryForUser(@NonNull UUID appUserId, @NonNull CategoryPostRequest categoryPostRequest) {
        if (!categoryRepository.isValidTransactionType(categoryPostRequest.getTransactionTypeId())) {
            throw new ResourceNotFoundException("Invalid transaction type");
        }

        if (!categoryRepository.checkUniqueConstraintOnCategory(
                appUserId,
                categoryPostRequest.getTransactionTypeId(),
                categoryPostRequest.getCategoryName())
        ) {
            throw new ResourceConflictException("Duplicate category");
        }

        categoryRepository.createCategory(appUserId, categoryPostRequest);
        return new CategoryPostResponse("New category created");
    }

    public List<CategoryGetResponse> getAllCategoriesForUser(@NonNull UUID appUserId, Optional<UUID> typeId) {
        if (typeId.isPresent()) {
            return categoryRepository.findCategoriesByTypeId(appUserId, typeId.get());
        }
        return categoryRepository.findAllCategoryByUserId(appUserId);
    }

    public boolean isInvalidTransactionType(UUID transactionTypeId) {
        return !categoryRepository.isValidTransactionType(transactionTypeId);
    }

    public boolean isInvalidTransactionCategory(UUID transactionTypeId, UUID transactionCategoryId) {
        return !categoryRepository.isValidTransactionCategory(transactionTypeId, transactionCategoryId);
    }
}
