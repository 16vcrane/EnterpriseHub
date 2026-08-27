package com.enterprisehub.business.vo;

import java.util.List;

public record ExpenseDetailVo(ExpenseVo expense, List<ExpenseItemVo> items) {
}
