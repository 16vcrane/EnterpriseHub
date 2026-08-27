package com.enterprisehub.application.dto;

import jakarta.validation.constraints.Size;

public record ApprovalActionRequest(@Size(max = 1000) String comment) {
}
