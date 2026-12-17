package com.perfin.perfin_api.category;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.category.dto.CategoryPostResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryGetResponse>> getCategoriesOfUser(Authentication authentication, @RequestParam Optional<UUID> typeId) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(categoryService.getAllCategoriesForUser(appUserId, typeId));
    }

    @PostMapping
    public ResponseEntity<CategoryPostResponse> createCategoryForUser(Authentication authentication, @Valid @RequestBody CategoryPostRequest categoryPostRequest) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(categoryService.createCategoryForUser(appUserId, categoryPostRequest));
    }

}
