package com.enterprisehub.business.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssetScrapRequest(@NotBlank @Size(max = 500) String remark) {
}
