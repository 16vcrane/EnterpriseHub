package com.enterprisehub.business.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.business.entity.AssetRecordEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AssetRecordMapper extends BaseMapper<AssetRecordEntity> {

    @Select("""
            select id, asset_id, operator_id, from_user_id, to_user_id, from_department_id, to_department_id,
                   action, remark, created_at
            from asset_record
            where asset_id = #{assetId}
            order by created_at asc, id asc
            """)
    List<AssetRecordEntity> selectByAssetId(@Param("assetId") Long assetId);
}
