package com.enterprisehub.business.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.business.entity.ExpenseItemEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ExpenseItemMapper extends BaseMapper<ExpenseItemEntity> {

    @Select("""
            select id, expense_id, expense_date, category_code, description, amount, invoice_file_id, created_at
            from expense_item
            where expense_id = #{expenseId}
            order by expense_date asc, id asc
            """)
    List<ExpenseItemEntity> selectByExpenseId(@Param("expenseId") Long expenseId);
}
