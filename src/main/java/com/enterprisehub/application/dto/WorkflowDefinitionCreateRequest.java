package com.enterprisehub.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record WorkflowDefinitionCreateRequest(
        @NotBlank @Size(max = 64) String definitionCode,
        @NotBlank @Size(max = 100) String definitionName,
        @NotBlank @Size(max = 32) String businessType,
        @Size(max = 255) String description,
        @NotEmpty @Valid List<WorkflowNodeRequest> nodes
) {
}
