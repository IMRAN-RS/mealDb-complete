package dev.imran.service;

import dev.imran.exception.UpstreamApiException;
import dev.imran.model.Category;
import dev.imran.model.Meal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Low-level HTTP client for TheMealDB upstream API.
 *
 * Responsibilities:
 *  - Build request URLs
 *  - Call the upstream API via RestTemplate
 *  - Map raw JSON (Map<String,Object>) to clean internal model objects
 *  - Throw UpstreamApiException on network / parse failures
 *
 * This class is intentionally cache-free. Caching lives in MealService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealDbClient {

    private final RestTemplate restTemplate;

    @Value("${mealdb.api.base-url}")
    private String baseUrl;

    // ── Meal queries ──────────────────────────────────────────────

    public List<Meal> searchByName(String name) {
        return fetchFullMeals(baseUrl + "/search.php?s=" + name);
    }

    public Optional<Meal> findById(String id) {
        List<Meal> meals = fetchFullMeals(baseUrl + "/lookup.php?i=" + id);
        return meals.isEmpty() ? Optional.empty() : Optional.of(meals.get(0));
    }

    public Optional<Meal> random() {
        List<Meal> meals = fetchFullMeals(baseUrl + "/random.php");
        return meals.isEmpty() ? Optional.empty() : Optional.of(meals.get(0));
    }

    public List<Meal> filterByCategory(String category) {
        return fetchSummaryMeals(baseUrl + "/filter.php?c=" + category);
    }

    public List<Meal> filterByArea(String area) {
        return fetchSummaryMeals(baseUrl + "/filter.php?a=" + area);
    }

    public List<Meal> filterByIngredient(String ingredient) {
        return fetchSummaryMeals(baseUrl + "/filter.php?i=" + ingredient);
    }

    // ── Metadata ──────────────────────────────────────────────────

    public List<Category> fetchCategories() {
        String url = baseUrl + "/categories.php";
        log.debug("GET {}", url);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
            if (resp == null) return Collections.emptyList();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> cats = (List<Map<String, Object>>) resp.get("categories");
            if (cats == null) return Collections.emptyList();

            List<Category> result = new ArrayList<>();
            for (Map<String, Object> c : cats) {
                result.add(Category.builder()
                        .id(str(c, "idCategory"))
                        .name(str(c, "strCategory"))
                        .thumbnail(str(c, "strCategoryThumb"))
                        .description(str(c, "strCategoryDescription"))
                        .build());
            }
            return result;
        } catch (Exception e) {
            throw new UpstreamApiException("Failed to fetch categories", e);
        }
    }

    public List<String> fetchAreas() {
        return fetchStringList(baseUrl + "/list.php?a=list", "strArea");
    }

    public List<String> fetchIngredients() {
        return fetchStringList(baseUrl + "/list.php?i=list", "strIngredient");
    }

    // ── Private helpers ───────────────────────────────────────────

    /**
     * Fetches full meal objects (with ingredients, instructions, youtube URL, etc.)
     * Used for: search by name, lookup by ID, random.
     */
    private List<Meal> fetchFullMeals(String url) {
        log.debug("GET {}", url);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
            if (resp == null) return Collections.emptyList();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> meals = (List<Map<String, Object>>) resp.get("meals");
            if (meals == null) return Collections.emptyList();

            List<Meal> result = new ArrayList<>();
            for (Map<String, Object> m : meals) {
                result.add(mapFullMeal(m));
            }
            return result;
        } catch (UpstreamApiException e) {
            throw e;
        } catch (Exception e) {
            throw new UpstreamApiException("Failed to fetch meals from: " + url, e);
        }
    }

    /**
     * Fetches summary meals (id, name, thumbnail only).
     * Used for: filter by category / area / ingredient endpoints.
     */
    private List<Meal> fetchSummaryMeals(String url) {
        log.debug("GET {}", url);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
            if (resp == null) return Collections.emptyList();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> meals = (List<Map<String, Object>>) resp.get("meals");
            if (meals == null) return Collections.emptyList();

            List<Meal> result = new ArrayList<>();
            for (Map<String, Object> m : meals) {
                result.add(Meal.builder()
                        .id(str(m, "idMeal"))
                        .name(str(m, "strMeal"))
                        .thumbnail(str(m, "strMealThumb"))
                        .build());
            }
            return result;
        } catch (UpstreamApiException e) {
            throw e;
        } catch (Exception e) {
            throw new UpstreamApiException("Failed to fetch filtered meals from: " + url, e);
        }
    }

    private List<String> fetchStringList(String url, String key) {
        log.debug("GET {}", url);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
            if (resp == null) return Collections.emptyList();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) resp.get("meals");
            if (items == null) return Collections.emptyList();

            List<String> result = new ArrayList<>();
            for (Map<String, Object> item : items) {
                String val = str(item, key);
                if (val != null) result.add(val);
            }
            return result;
        } catch (Exception e) {
            throw new UpstreamApiException("Failed to fetch list from: " + url, e);
        }
    }

    /**
     * Maps a raw MealDB JSON object to our Meal model.
     * Handles the strIngredient1..20 / strMeasure1..20 pattern.
     */
    private Meal mapFullMeal(Map<String, Object> m) {
        List<Meal.Ingredient> ingredients = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String name    = str(m, "strIngredient" + i);
            String measure = str(m, "strMeasure" + i);
            if (name != null && !name.isBlank()) {
                ingredients.add(Meal.Ingredient.builder()
                        .name(name.trim())
                        .measure(measure != null ? measure.trim() : "")
                        .build());
            }
        }

        return Meal.builder()
                .id(str(m, "idMeal"))
                .name(str(m, "strMeal"))
                .category(str(m, "strCategory"))
                .area(str(m, "strArea"))
                .instructions(str(m, "strInstructions"))
                .thumbnail(str(m, "strMealThumb"))
                .youtubeUrl(str(m, "strYoutube"))
                .sourceUrl(str(m, "strSource"))
                .tags(str(m, "strTags"))
                .ingredients(ingredients.isEmpty() ? null : ingredients)
                .build();
    }

    /** Safely extract a non-blank string from a raw JSON map. */
    private String str(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof String s && !s.isBlank()) return s;
        return null;
    }
}


