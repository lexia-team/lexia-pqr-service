package com.lexia.pqr.dto;

import com.lexia.pqr.model.PqrStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Payload to move a PQR to a new lifecycle status")
public class UpdatePqrStatusRequest {

    @NotNull(message = "New status is required")
    @Schema(description = "Target status", example = "UNDER_REVIEW")
    private PqrStatus status;

    @Size(max = 5000, message = "Response must not exceed 5000 characters")
    @Schema(description = "Official response to the citizen. Required when moving to RESOLVED.",
            example = "Your request was reviewed and the legal advisory has been scheduled.")
    private String response;
}
