package com.perfin.perfin_api.category;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.category.dto.CategoryPostResponse;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import com.perfin.perfin_api.config.SecurityConfig;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.exception_handler.GlobalExceptionHandler;
import com.perfin.perfin_api.security.JwtAuthenticationEntryPoint;
import com.perfin.perfin_api.security.JwtAuthenticationFilter;
import com.perfin.perfin_api.security.JwtService;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
@DisplayName("CategoryController")
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private JwtService jwtService;

    private final UUID userId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    @Nested
    @DisplayName("GET /api/v1/users/me/categories")
    class GetCategories {

        @Test
        @DisplayName("should return 401 when unauthenticated")
        void should_return401_when_unauthenticated() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/categories"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("should return all categories when typeId is omitted")
        void should_returnAllCategories_when_typeIdOmitted() throws Exception {
            List<CategoryGetResponse> categories = List.of(
                    new CategoryGetResponse(categoryId, "Groceries", new TransactionTypeResponse(typeId, "EXPENSE"))
            );
            when(categoryService.getAllCategoriesForUser(userId, Optional.empty())).thenReturn(categories);

            mockMvc.perform(get("/api/v1/users/me/categories")
                            .with(user(userId.toString())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].categoryId").value(categoryId.toString()))
                    .andExpect(jsonPath("$[0].categoryName").value("Groceries"))
                    .andExpect(jsonPath("$[0].type.typeName").value("EXPENSE"));
        }

        @Test
        @DisplayName("should filter by typeId when query parameter is provided")
        void should_filterCategories_when_typeIdProvided() throws Exception {
            List<CategoryGetResponse> categories = List.of(
                    new CategoryGetResponse(categoryId, "Salary", new TransactionTypeResponse(typeId, "INCOME"))
            );
            when(categoryService.getAllCategoriesForUser(userId, Optional.of(typeId))).thenReturn(categories);

            mockMvc.perform(get("/api/v1/users/me/categories")
                            .param("typeId", typeId.toString())
                            .with(user(userId.toString())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].categoryName").value("Salary"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when typeId is not a valid UUID")
        void should_return400_when_typeIdInvalidUuid() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/categories")
                            .param("typeId", "not-a-uuid")
                            .with(user(userId.toString())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/users/me/categories")
    class CreateCategory {

        @Test
        @DisplayName("should return 200 OK when category is created")
        void should_return200_when_categoryCreated() throws Exception {
            CategoryPostRequest req = new CategoryPostRequest(typeId, "Groceries");
            when(categoryService.createCategoryForUser(eq(userId), any(CategoryPostRequest.class)))
                    .thenReturn(new CategoryPostResponse("New category created"));

            mockMvc.perform(post("/api/v1/users/me/categories")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("New category created"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when categoryName is blank")
        void should_return400_when_categoryNameBlank() throws Exception {
            CategoryPostRequest req = new CategoryPostRequest(typeId, "  ");

            mockMvc.perform(post("/api/v1/users/me/categories")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("should return 404 Not Found when transaction type is invalid")
        void should_return404_when_transactionTypeInvalid() throws Exception {
            CategoryPostRequest req = new CategoryPostRequest(typeId, "Groceries");
            when(categoryService.createCategoryForUser(eq(userId), any(CategoryPostRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Invalid transaction type"));

            mockMvc.perform(post("/api/v1/users/me/categories")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Invalid transaction type"));
        }

        @Test
        @DisplayName("should return 409 Conflict when category is duplicate")
        void should_return409_when_categoryDuplicate() throws Exception {
            CategoryPostRequest req = new CategoryPostRequest(typeId, "Groceries");
            when(categoryService.createCategoryForUser(eq(userId), any(CategoryPostRequest.class)))
                    .thenThrow(new ResourceConflictException("Duplicate category"));

            mockMvc.perform(post("/api/v1/users/me/categories")
                            .with(user(userId.toString()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Duplicate category"));
        }
    }
}
