package dev.imran.test.mealdb.Service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for MealDbClient.
 * Uses Mockito to mock RestTemplate so no real HTTP calls are made.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MealDbClient Unit Tests")
class MealDbClientTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private MealDbClient mealDbClient;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                mealDbClient,
                "baseUrl",
                "https://www.themealdb.com/api/json/v1/1"
        );
    }

    // ── Helper: build a raw meal map the way MealDB API returns it ──

    private Map<String, Object> rawMealMap(String id, String name, String category, String area) {
        Map<String, Object> m = new HashMap<>();
        m.put("idMeal", id);
        m.put("strMeal", name);
        m.put("strCategory", category);
        m.put("strArea", area);
        m.put("strInstructions", "Cook it well.");
        m.put("strMealThumb", "https://thumb.url/" + id);
        m.put("strYoutube", "https://youtube.com/watch?v=abc");
        m.put("strSource", "https://source.url");
        m.put("strTags", "Chicken,Easy");
        m.put("strIngredient1", "Chicken");
        m.put("strMeasure1", "500g");
        m.put("strIngredient2", "Garlic");
        m.put("strMeasure2", "3 cloves");
        for (int i = 3; i <= 20; i++) {
            m.put("strIngredient" + i, "");
            m.put("strMeasure" + i, "");
        }
        return m;
    }

    private Map<String, Object> rawSummaryMap(String id, String name) {
        Map<String, Object> m = new HashMap<>();
        m.put("idMeal", id);
        m.put("strMeal", name);
        m.put("strMealThumb", "https://thumb.url/" + id);
        return m;
    }

    // ── searchByName ─────────────────────────────────────────────

    @Test
    @DisplayName("searchByName returns mapped meals from API response")
    void searchByName_returnsMappedMeals() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(rawMealMap("52772", "Chicken Tikka", "Chicken", "Indian")));

        when(restTemplate.getForObject(contains("search.php?s=chicken"), eq(Map.class)))
                .thenReturn(response);

        List<Meal> result = mealDbClient.searchByName("chicken");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("52772");
        assertThat(result.get(0).getName()).isEqualTo("Chicken Tikka");
        assertThat(result.get(0).getCategory()).isEqualTo("Chicken");
        assertThat(result.get(0).getIngredients()).hasSize(2);
        assertThat(result.get(0).getIngredients().get(0).getName()).isEqualTo("Chicken");
    }

    @Test
    @DisplayName("searchByName returns empty list when API returns null meals")
    void searchByName_returnsEmpty_whenNullMeals() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", null);

        when(restTemplate.getForObject(contains("search.php"), eq(Map.class)))
                .thenReturn(response);

        List<Meal> result = mealDbClient.searchByName("notfound");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("searchByName throws UpstreamApiException on RestTemplate failure")
    void searchByName_throwsUpstream_onNetworkError() {
        when(restTemplate.getForObject(anyString(), eq(Map.class)))
                .thenThrow(new RestClientException("Network error"));

        assertThatThrownBy(() -> mealDbClient.searchByName("chicken"))
                .isInstanceOf(UpstreamApiException.class);
    }

    // ── findById ─────────────────────────────────────────────────

    @Test
    @DisplayName("findById returns Optional with meal when found")
    void findById_returnsOptionalMeal() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(rawMealMap("52772", "Chicken Tikka", "Chicken", "Indian")));

        when(restTemplate.getForObject(contains("lookup.php?i=52772"), eq(Map.class)))
                .thenReturn(response);

        Optional<Meal> result = mealDbClient.findById("52772");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo("52772");
        assertThat(result.get().getYoutubeUrl()).isEqualTo("https://youtube.com/watch?v=abc");
    }

    @Test
    @DisplayName("findById returns empty Optional when not found")
    void findById_returnsEmpty_whenNotFound() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", null);

        when(restTemplate.getForObject(contains("lookup.php"), eq(Map.class)))
                .thenReturn(response);

        Optional<Meal> result = mealDbClient.findById("99999");
        assertThat(result).isEmpty();
    }

    // ── random ───────────────────────────────────────────────────

    @Test
    @DisplayName("random returns a meal")
    void random_returnsMeal() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(rawMealMap("11111", "Random Meal", "Beef", "British")));

        when(restTemplate.getForObject(contains("random.php"), eq(Map.class)))
                .thenReturn(response);

        Optional<Meal> result = mealDbClient.random();

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Random Meal");
    }

    // ── filterByCategory ─────────────────────────────────────────

    @Test
    @DisplayName("filterByCategory returns summary meals")
    void filterByCategory_returnsSummaryMeals() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(
                rawSummaryMap("1", "Chicken Tikka"),
                rawSummaryMap("2", "Butter Chicken")
        ));

        when(restTemplate.getForObject(contains("filter.php?c=Chicken"), eq(Map.class)))
                .thenReturn(response);

        List<Meal> result = mealDbClient.filterByCategory("Chicken");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("Chicken Tikka");
        assertThat(result.get(0).getInstructions()).isNull(); // summary only
    }

    // ── filterByArea ─────────────────────────────────────────────

    @Test
    @DisplayName("filterByArea returns summary meals")
    void filterByArea_returnsSummaryMeals() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(rawSummaryMap("3", "Pasta Carbonara")));

        when(restTemplate.getForObject(contains("filter.php?a=Italian"), eq(Map.class)))
                .thenReturn(response);

        List<Meal> result = mealDbClient.filterByArea("Italian");
        assertThat(result).hasSize(1);
    }

    // ── filterByIngredient ───────────────────────────────────────

    @Test
    @DisplayName("filterByIngredient returns summary meals")
    void filterByIngredient_returnsSummaryMeals() {
        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(rawSummaryMap("4", "Salmon Salad")));

        when(restTemplate.getForObject(contains("filter.php?i=Salmon"), eq(Map.class)))
                .thenReturn(response);

        List<Meal> result = mealDbClient.filterByIngredient("Salmon");
        assertThat(result).hasSize(1);
    }

    // ── fetchCategories ──────────────────────────────────────────

    @Test
    @DisplayName("fetchCategories returns mapped categories")
    void fetchCategories_returnsMappedCategories() {
        Map<String, Object> cat = new HashMap<>();
        cat.put("idCategory", "1");
        cat.put("strCategory", "Chicken");
        cat.put("strCategoryThumb", "https://thumb.url/chicken");
        cat.put("strCategoryDescription", "All chicken meals");

        Map<String, Object> response = new HashMap<>();
        response.put("categories", List.of(cat));

        when(restTemplate.getForObject(contains("categories.php"), eq(Map.class)))
                .thenReturn(response);

        List<Category> result = mealDbClient.fetchCategories();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Chicken");
        assertThat(result.get(0).getDescription()).isEqualTo("All chicken meals");
    }

    @Test
    @DisplayName("fetchCategories throws UpstreamApiException on failure")
    void fetchCategories_throwsUpstream_onNetworkError() {
        when(restTemplate.getForObject(contains("categories.php"), eq(Map.class)))
                .thenThrow(new RestClientException("timeout"));

        assertThatThrownBy(() -> mealDbClient.fetchCategories())
                .isInstanceOf(UpstreamApiException.class);
    }

    // ── fetchAreas ───────────────────────────────────────────────

    @Test
    @DisplayName("fetchAreas returns list of area strings")
    void fetchAreas_returnsStrings() {
        Map<String, Object> item1 = new HashMap<>(); item1.put("strArea", "Italian");
        Map<String, Object> item2 = new HashMap<>(); item2.put("strArea", "Japanese");

        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(item1, item2));

        when(restTemplate.getForObject(contains("list.php?a=list"), eq(Map.class)))
                .thenReturn(response);

        List<String> result = mealDbClient.fetchAreas();

        assertThat(result).containsExactly("Italian", "Japanese");
    }

    // ── fetchIngredients ─────────────────────────────────────────

    @Test
    @DisplayName("fetchIngredients returns list of ingredient strings")
    void fetchIngredients_returnsStrings() {
        Map<String, Object> item1 = new HashMap<>(); item1.put("strIngredient", "Chicken");
        Map<String, Object> item2 = new HashMap<>(); item2.put("strIngredient", "Garlic");

        Map<String, Object> response = new HashMap<>();
        response.put("meals", List.of(item1, item2));

        when(restTemplate.getForObject(contains("list.php?i=list"), eq(Map.class)))
                .thenReturn(response);

        List<String> result = mealDbClient.fetchIngredients();

        assertThat(result).containsExactly("Chicken", "Garlic");
    }
}

