package backend.academy.linktracker.scrapper.controller;

import java.util.List;

public record ApiErrorResponse(
        String description, String code, String exceptionName, String exceptionMessage, List<String> stacktrace) {
    public static ApiErrorResponse of(String description, int code) {
        return new ApiErrorResponse(description, Integer.toString(code), null, null, List.of());
    }
}
