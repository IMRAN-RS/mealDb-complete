package dev.imran.service;

import dev.imran.config.CacheConfig;
import dev.imran.exception.MealNotFoundException;
import dev.imran.model.Category;
import dev.imran.model.Meal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Business-layer service for meal data.
 *
 * Owns the caching strategy:
 *  - Search / filter results are cached with Caffeine TTL (default 30 min)
 *  - Static metadata (categories, areas, ingredients) is additionally
 *    evicted every 6 hours via a scheduled job
 *  - Random meal is NEVER cached (should always be fresh)
 *
 * All cache misses are logged at DEBUG level so you can verify
 * caching behaviour without a profiler.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealService {

    private final MealDbClient client;

    // ── Meal queries ──────────────────────────────────────────────

    @Cacheable(value = CacheConfig.MEALS_BY_NAME, key = "#name.trim().toLowerCase()")
    public List<Meal> searchByName(String name) {
        log.debug("Cache MISS [mealsByName] key={}", name);
        return client.searchByName(name.trim());
    }

    @Cacheable(value = CacheConfig.MEAL_BY_ID, key = "#id")
    public Meal findById(String id) {
        log.debug("Cache MISS [mealById] key={}", id);
        return client.findById(id)
                .orElseThrow(() -> new MealNotFoundException(id));
    }

    /** Random meal – always live, never cached. */
    public Meal random() {
        return client.random()
                .orElseThrow(() -> new RuntimeException("Could not fetch a random meal from upstream"));
    }

    @Cacheable(value = CacheConfig.MEALS_BY_CATEGORY, key = "#category.trim().toLowerCase()")
    public List<Meal> filterByCategory(String category) {
        log.debug("Cache MISS [mealsByCategory] key={}", category);
        return client.filterByCategory(category.trim());
    }

    @Cacheable(value = CacheConfig.MEALS_BY_AREA, key = "#area.trim().toLowerCase()")
    public List<Meal> filterByArea(String area) {
        log.debug("Cache MISS [mealsByArea] key={}", area);
        return client.filterByArea(area.trim());
    }

    @Cacheable(value = CacheConfig.MEALS_BY_INGREDIENT, key = "#ingredient.trim().toLowerCase()")
    public List<Meal> filterByIngredient(String ingredient) {
        log.debug("Cache MISS [mealsByIngredient] key={}", ingredient);
        return client.filterByIngredient(ingredient.trim());
    }

    // ── Metadata ──────────────────────────────────────────────────

    @Cacheable(CacheConfig.CATEGORIES)
    public List<Category> getCategories() {
        log.debug("Cache MISS [categories]");
        return client.fetchCategories();
    }

    @Cacheable(CacheConfig.AREAS)
    public List<String> getAreas() {
        log.debug("Cache MISS [areas]");
        return client.fetchAreas();
    }

    @Cacheable(CacheConfig.INGREDIENTS)
    public List<String> getIngredients() {
        log.debug("Cache MISS [ingredients]");
        return client.fetchIngredients();
    }

    // ── Scheduled cache eviction ──────────────────────────────────

    /**
     * Evict static metadata caches every 6 hours so they
     * stay reasonably fresh without hammering the upstream API.
     * Dynamic caches (meal lookups / searches) rely on Caffeine TTL.
     */
    @Scheduled(fixedRateString = "PT6H")
    @CacheEvict(value = {
            CacheConfig.CATEGORIES,
            CacheConfig.AREAS,
            CacheConfig.INGREDIENTS
    }, allEntries = true)
    public void evictStaticCaches() {
        log.info("Scheduled eviction: categories, areas, ingredients caches cleared");
    }
}

