package se.lexicon.flightbooking_api.model;

public record ToolResult<T>(
        boolean success,
        String message,
        T data
) {
    public static <T> ToolResult<T> ok(String message, T data) {
        return new ToolResult<>(true, message, data);
    }

    public static <T> ToolResult<T> error(String message) {
        return new ToolResult<>(false, message, null);
    }
}