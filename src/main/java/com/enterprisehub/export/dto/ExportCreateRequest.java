package com.enterprisehub.export.dto;

import com.enterprisehub.export.domain.ExportType;
import jakarta.validation.constraints.NotNull;

public record ExportCreateRequest(@NotNull ExportType exportType) {
}
