package com.perfin.perfin_api.category;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.category.dto.CategoryPostResponse;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Nested
    @DisplayName("createCategoryForUser")
    class CreateCategoryForUser {

        @Test
        @DisplayName("should create category when transaction type is valid and name is unique")
        void should_createCategory_when_validAndUnique() {
            UUID userId = UUID.randomUUID();
            UUID typeId = UUID.randomUUID();
            CategoryPostRequest request = new CategoryPostRequest(typeId, "Groceries");

            when(categoryRepository.isValidTransactionType(typeId)).thenReturn(true);
            when(categoryRepository.checkUniqueConstraintOnCategory(userId, typeId, "Groceries")).thenReturn(true);

            CategoryPostResponse response = categoryService.createCategoryForUser(userId, request);

            assertThat(response.message()).isEqualTo("New category created");
            verify(categoryRepository).createCategory(userId, request);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when transaction type is invalid")
        void should_throwNotFound_when_transactionTypeInvalid() {
            UUID userId = UUID.randomUUID();
            UUID typeId = UUID.randomUUID();
            CategoryPostRequest request = new CategoryPostRequest(typeId, "Groceries");

            when(categoryRepository.isValidTransactionType(typeId)).thenReturn(false);

            assertThatThrownBy(() -> categoryService.createCategoryForUser(userId, request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Invalid transaction type");

            verify(categoryRepository, never()).createCategory(any(), any());
        }

        @Test
        @DisplayName("should throw ResourceConflictException when category is duplicate")
        void should_throwConflict_when_categoryDuplicate() {
            UUID userId = UUID.randomUUID();
            UUID typeId = UUID.randomUUID();
            CategoryPostRequest request = new CategoryPostRequest(typeId, "Groceries");

            when(categoryRepository.isValidTransactionType(typeId)).thenReturn(true);
            when(categoryRepository.checkUniqueConstraintOnCategory(userId, typeId, "Groceries")).thenReturn(false);

            assertThatThrownBy(() -> categoryService.createCategoryForUser(userId, request))
                    .isInstanceOf(ResourceConflictException.class)
                    .hasMessage("Duplicate category");

            verify(categoryRepository, never()).createCategory(any(), any());
        }
    }

    @Nested
    @DisplayName("getAllCategoriesForUser")
    class GetAllCategoriesForUser {

        @Test
        @DisplayName("should filter by typeId when typeId is present")
        void should_findByTypeId_when_typeIdPresent() {
            UUID userId = UUID.randomUUID();
            UUID typeId = UUID.randomUUID();
            List<CategoryGetResponse> expected = List.of(
                    new CategoryGetResponse(UUID.randomUUID(), "Salary", new TransactionTypeResponse(typeId, "INCOME"))
            );

            when(categoryRepository.findCategoriesByTypeId(userId, typeId)).thenReturn(expected);

            List<CategoryGetResponse> actual = categoryService.getAllCategoriesForUser(userId, Optional.of(typeId));

            assertThat(actual).isEqualTo(expected);
            verify(categoryRepository).findCategoriesByTypeId(userId, typeId);
            verify(categoryRepository, never()).findAllCategoryByUserId(any());
        }

        @Test
        @DisplayName("should return all categories when typeId is empty")
        void should_findAll_when_typeIdEmpty() {
            UUID userId = UUID.randomUUID();
            List<CategoryGetResponse> expected = List.of(
                    new CategoryGetResponse(
                            UUID.randomUUID(),
                            "Food",
                            new TransactionTypeResponse(UUID.randomUUID(), "EXPENSE")
                    )
            );

            when(categoryRepository.findAllCategoryByUserId(userId)).thenReturn(expected);

            List<CategoryGetResponse> actual = categoryService.getAllCategoriesForUser(userId, Optional.empty());

            assertThat(actual).isEqualTo(expected);
            verify(categoryRepository).findAllCategoryByUserId(userId);
            verify(categoryRepository, never()).findCategoriesByTypeId(any(), any());
        }
    }

    @Nested
    @DisplayName("validation helpers")
    class ValidationHelpers {

        @Test
        @DisplayName("should negate repository validity checks")
        void should_negateRepositoryChecks() {
            UUID typeId = UUID.randomUUID();
            UUID categoryId = UUID.randomUUID();

            when(categoryRepository.isValidTransactionType(typeId)).thenReturn(false);
            when(categoryRepository.isValidTransactionCategory(typeId, categoryId)).thenReturn(true);

            assertThat(categoryService.isInvalidTransactionType(typeId)).isTrue();
            assertThat(categoryService.isInvalidTransactionCategory(typeId, categoryId)).isFalse();
        }
    }
}
