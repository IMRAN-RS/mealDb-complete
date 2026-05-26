package dev.imran.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Generic API response envelope.
 *
 * Every endpoint returns:
 * {
 *   "success": true|false,
 *   "count":   N,          // present only for list responses
 *   "data":    ...,        // present on success
 *   "message": "..."       // present on error
 * }
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private Integer count;
    private T data;
    private String message;

    // ── Factory helpers ───────────────────────────────────────────

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .build();
    }

    public static <T> ApiResponse<List<T>> ok(List<T> list) {
        return ApiResponse.<List<T>>builder()
                .success(true)
                .count(list != null ? list.size() : 0)
                .data(list)
                .build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .build();
    }
}

