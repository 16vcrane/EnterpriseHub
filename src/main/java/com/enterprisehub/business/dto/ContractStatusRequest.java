package com.enterprisehub.business.dto;

import com.enterprisehub.business.domain.ContractStatus;
import jakarta.validation.constraints.NotNull;

public record ContractStatusRequest(@NotNull ContractStatus status) {
}
