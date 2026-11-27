package com.lexia.pqr.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standardized error response")
public class ErrorResponse {

    @Schema(description = "When the error occurred")
    private LocalDateTime timestamp;

    @Schema(description = "HTTP status code", example = "404")
    private int status;

    @Schema(description = "HTTP reason", example = "Not Found")
    private String error;

    @Schema(description = "Human-readable message", example = "No PQR found with filing number: PQR-2026-0000")
    private String message;

    @Schema(description = "Request path", example = "/api/v1/pqrs/radicado/PQR-2026-0000")
    private String path;

    @Schema(description = "Field-level validation errors, when applicable")
    private Map<String, String> validationErrors;
}
