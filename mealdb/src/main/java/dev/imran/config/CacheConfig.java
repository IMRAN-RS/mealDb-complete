package dev.imran.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    // ── Cache name constants ──────────────────────────────────────
    public static final String MEALS_BY_NAME       = "mealsByName";
    public static final String MEALS_BY_CATEGORY   = "mealsByCategory";
    public static final String MEALS_BY_AREA       = "mealsByArea";
    public static final String MEALS_BY_INGREDIENT = "mealsByIngredient";
    public static final String MEAL_BY_ID          = "mealById";
    public static final String CATEGORIES          = "categories";
    public static final String AREAS               = "areas";
    public static final String INGREDIENTS         = "ingredients";

    @Value("${cache.ttl-minutes:30}")
    private long ttlMinutes;

    @Value("${cache.max-size:500}")
    private long maxSize;

    @Bean
    public Caffeine<Object, Object> caffeineSpec() {
        return Caffeine.newBuilder()
                .expireAfterWrite(ttlMinutes, TimeUnit.MINUTES)
                .maximumSize(maxSize)
                .recordStats();
    }

    @Bean
    public CacheManager cacheManager(Caffeine<Object, Object> caffeine) {

        CaffeineCacheManager manager = new CaffeineCacheManager(
                MEALS_BY_NAME,
                MEALS_BY_CATEGORY,
                MEALS_BY_AREA,
                MEALS_BY_INGREDIENT,
                MEAL_BY_ID,
                CATEGORIES,
                AREAS,
                INGREDIENTS
        );

        manager.setCaffeine(caffeine);

        return manager;
    }
}