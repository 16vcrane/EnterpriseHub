package com.enterprisehub.business.dto;

import jakarta.validation.constraints.Size;

public record AssetReturnRequest(@Size(max = 500) String remark) {
}
