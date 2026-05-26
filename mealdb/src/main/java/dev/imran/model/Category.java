package dev.imran.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

/**
 * Simplified Category DTO.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Category {
    private String id;
    private String name;
    private String thumbnail;
    private String description;
}
