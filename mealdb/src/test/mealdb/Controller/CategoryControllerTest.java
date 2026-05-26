package dev.imran.test.mealdb.Controller;
import dev.imran.exception.GlobalExceptionHandler;
import dev.imran.model.Category;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for CategoryController.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryController Unit Tests")
class CategoryControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MealService mealService;

    @InjectMocks
    private CategoryController categoryController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(categoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/categories returns 200 with categories list")
    void getCategories_returns200() throws Exception {
        Category cat = Category.builder()
                .id("1").name("Chicken")
                .thumbnail("https://thumb.url")
                .description("Chicken meals")
                .build();
        when(mealService.getCategories()).thenReturn(List.of(cat));

        mockMvc.perform(get("/api/v1/categories").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Chicken"))
                .andExpect(jsonPath("$.data[0].thumbnail").value("https://thumb.url"));
    }

    @Test
    @DisplayName("GET /api/v1/areas returns 200 with areas list")
    void getAreas_returns200() throws Exception {
        when(mealService.getAreas()).thenReturn(List.of("Italian", "Japanese", "Indian"));

        mockMvc.perform(get("/api/v1/areas").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.data[0]").value("Italian"));
    }

    @Test
    @DisplayName("GET /api/v1/ingredients returns 200 with ingredients list")
    void getIngredients_returns200() throws Exception {
        when(mealService.getIngredients()).thenReturn(List.of("Chicken", "Garlic", "Olive Oil"));

        mockMvc.perform(get("/api/v1/ingredients").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(3));
    }

    @Test
    @DisplayName("GET /api/v1/categories returns empty list when no categories")
    void getCategories_returnsEmpty_whenNone() throws Exception {
        when(mealService.getCategories()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(0));
    }
}

