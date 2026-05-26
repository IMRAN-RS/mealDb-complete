package dev.imran.controller;

import dev.imran.model.ApiResponse;
import dev.imran.model.Category;
import dev.imran.service.MealService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller – metadata resources.
 *
 * ┌──────────────────────────────────────────────────────────────────┐
 * │  GET /api/v1/categories   All categories (with thumbnails)      │
 * │  GET /api/v1/areas        All cuisine areas                     │
 * │  GET /api/v1/ingredients  All ingredients                       │
 * └──────────────────────────────────────────────────────────────────┘
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CategoryController {

    private final MealService mealService;

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Category>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(mealService.getCategories()));
    }

    @GetMapping("/areas")
    public ResponseEntity<ApiResponse<List<String>>> areas() {
        return ResponseEntity.ok(ApiResponse.ok(mealService.getAreas()));
    }

    @GetMapping("/ingredients")
    public ResponseEntity<ApiResponse<List<String>>> ingredients() {
        return ResponseEntity.ok(ApiResponse.ok(mealService.getIngredients()));
    }
}
