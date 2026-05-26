package dev.imran.test.mealdb.Controller;
import dev.imran.exception.GlobalExceptionHandler;
import dev.imran.exception.MealNotFoundException;
import dev.imran.model.Meal;
import dev.imran.service.MealService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for MealController using MockMvc (no Spring context loaded).
 * Tests HTTP layer: status codes, JSON shape, error responses.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MealController Unit Tests")
class MealControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MealService mealService;

    @InjectMocks
    private MealController mealController;

    private Meal sampleMeal;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(mealController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleMeal = Meal.builder()
                .id("52772")
                .name("Teriyaki Chicken Casserole")
                .category("Chicken")
                .area("Japanese")
                .thumbnail("https://www.themealdb.com/images/media/meals/wvpsxx1468256321.jpg")
                .build();
    }

    // ── GET /api/v1/meals/search ──────────────────────────────────

    @Test
    @DisplayName("GET /search?q=chicken returns 200 with meals list")
    void search_returns200_withResults() throws Exception {
        when(mealService.searchByName("chicken")).thenReturn(List.of(sampleMeal));

        mockMvc.perform(get("/api/v1/meals/search")
                        .param("q", "chicken")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.data[0].id").value("52772"))
                .andExpect(jsonPath("$.data[0].name").value("Teriyaki Chicken Casserole"));
    }

    @Test
    @DisplayName("GET /search?q= returns 400 when query is blank")
    void search_returns400_whenQueryBlank() throws Exception {
        mockMvc.perform(get("/api/v1/meals/search")
                        .param("q", "")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("GET /search?q=xyz returns 200 with empty list when no results")
    void search_returns200_withEmptyList_whenNoResults() throws Exception {
        when(mealService.searchByName("xyz123")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/meals/search")
                        .param("q", "xyz123")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    // ── GET /api/v1/meals/random ──────────────────────────────────

    @Test
    @DisplayName("GET /random returns 200 with a meal")
    void random_returns200_withMeal() throws Exception {
        when(mealService.random()).thenReturn(sampleMeal);

        mockMvc.perform(get("/api/v1/meals/random")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("52772"))
                .andExpect(jsonPath("$.data.name").value("Teriyaki Chicken Casserole"));
    }

    // ── GET /api/v1/meals/{id} ────────────────────────────────────

    @Test
    @DisplayName("GET /{id} returns 200 with meal detail")
    void getById_returns200_whenFound() throws Exception {
        when(mealService.findById("52772")).thenReturn(sampleMeal);

        mockMvc.perform(get("/api/v1/meals/52772")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("52772"))
                .andExpect(jsonPath("$.data.category").value("Chicken"));
    }

    @Test
    @DisplayName("GET /{id} returns 404 when meal not found")
    void getById_returns404_whenNotFound() throws Exception {
        when(mealService.findById("99999"))
                .thenThrow(new MealNotFoundException("99999"));

        mockMvc.perform(get("/api/v1/meals/99999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("99999")));
    }

    // ── GET /api/v1/meals?category= ───────────────────────────────

    @Test
    @DisplayName("GET /meals?category=Chicken returns filtered list")
    void filter_byCategory_returns200() throws Exception {
        when(mealService.filterByCategory("Chicken")).thenReturn(List.of(sampleMeal));

        mockMvc.perform(get("/api/v1/meals")
                        .param("category", "Chicken")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    @DisplayName("GET /meals?area=Italian returns filtered list")
    void filter_byArea_returns200() throws Exception {
        when(mealService.filterByArea("Italian")).thenReturn(List.of(sampleMeal));

        mockMvc.perform(get("/api/v1/meals")
                        .param("area", "Italian")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("GET /meals?ingredient=Chicken returns filtered list")
    void filter_byIngredient_returns200() throws Exception {
        when(mealService.filterByIngredient("Chicken")).thenReturn(List.of(sampleMeal));

        mockMvc.perform(get("/api/v1/meals")
                        .param("ingredient", "Chicken")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("GET /meals with no filter params returns 400")
    void filter_returns400_whenNoParams() throws Exception {
        mockMvc.perform(get("/api/v1/meals")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}

