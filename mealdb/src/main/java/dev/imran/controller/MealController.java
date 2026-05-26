package dev.imran.controller;
import dev.imran.service.MealService;
import dev.imran.model.ApiResponse;
import dev.imran.model.Meal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller – meal resources.
 *
 * Base path : /api/v1/meals
 *
 * ┌─────────────────────────────────────────────────────────────────────┐
 * │  GET /api/v1/meals/search?q={name}          Search by name         │
 * │  GET /api/v1/meals/random                   Random meal            │
 * │  GET /api/v1/meals/{id}                     Meal detail by ID      │
 * │  GET /api/v1/meals?category={category}      Filter by category     │
 * │  GET /api/v1/meals?area={area}              Filter by cuisine      │
 * │  GET /api/v1/meals?ingredient={ingredient}  Filter by ingredient   │
 * └─────────────────────────────────────────────────────────────────────┘
 */
@RestController
@RequestMapping("/api/v1/meals")
@RequiredArgsConstructor
public class MealController {

    private final MealService mealService;

    /**
     * Search meals by name (partial match supported by upstream API).
     * GET /api/v1/meals/search?q=chicken
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Meal>>> search(
            @RequestParam("q") String query) {

        if (query == null || query.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Query parameter 'q' must not be blank"));
        }
        return ResponseEntity.ok(ApiResponse.ok(mealService.searchByName(query)));
    }

    /**
     * Returns a single random meal (never cached).
     * GET /api/v1/meals/random
     */
    @GetMapping("/random")
    public ResponseEntity<ApiResponse<Meal>> random() {
        return ResponseEntity.ok(ApiResponse.ok(mealService.random()));
    }

    /**
     * Full meal detail by numeric ID.
     * GET /api/v1/meals/52772
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Meal>> getById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(mealService.findById(id)));
    }

    /**
     * Filter meals by one of: category, area, ingredient.
     * Exactly one filter parameter must be provided.
     *
     * GET /api/v1/meals?category=Seafood
     * GET /api/v1/meals?area=Italian
     * GET /api/v1/meals?ingredient=Salmon
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<Meal>>> filter(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String ingredient) {

        if (category != null && !category.isBlank()) {
            return ResponseEntity.ok(ApiResponse.ok(mealService.filterByCategory(category)));
        }
        if (area != null && !area.isBlank()) {
            return ResponseEntity.ok(ApiResponse.ok(mealService.filterByArea(area)));
        }
        if (ingredient != null && !ingredient.isBlank()) {
            return ResponseEntity.ok(ApiResponse.ok(mealService.filterByIngredient(ingredient)));
        }

        return ResponseEntity.badRequest()
                .body(ApiResponse.error("Provide at least one filter: category, area, or ingredient"));
    }
}
