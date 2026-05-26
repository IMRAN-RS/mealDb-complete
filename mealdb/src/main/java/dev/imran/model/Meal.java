package dev.imran.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Simplified Meal DTO returned by every meal endpoint.
 * Null fields are omitted from JSON output to keep payloads lean.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Meal {

    private String id;
    private String name;
    private String category;
    private String area;
    private String instructions;
    private String thumbnail;
    private String youtubeUrl;
    private String sourceUrl;
    private String tags;
    private List<Ingredient> ingredients;

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Ingredient {
        private String name;
        private String measure;
    }
}

