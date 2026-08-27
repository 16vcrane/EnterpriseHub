package com.enterprisehub.outbox.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.outbox.entity.OutboxEventEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEventEntity> {

    @Select("""
            select id, event_id, aggregate_type, aggregate_id, event_type, payload_json, status,
                   retry_count, next_retry_at, published_at, last_error, created_at, updated_at
            from outbox_event
            where status = 'NEW'
               or (status = 'FAILED' and next_retry_at <= UTC_TIMESTAMP(3) and retry_count < 10)
            order by id
            limit #{limit}
            """)
    List<OutboxEventEntity> selectDispatchable(@Param("limit") int limit);

    @Update("""
            update outbox_event
            set status = 'PUBLISHED', published_at = #{publishedAt}, next_retry_at = null,
                last_error = null, updated_at = #{publishedAt}
            where id = #{id} and status <> 'PUBLISHED'
            """)
    int markPublished(@Param("id") Long id, @Param("publishedAt") LocalDateTime publishedAt);

    @Update("""
            update outbox_event
            set status = 'FAILED', retry_count = #{retryCount}, next_retry_at = #{nextRetryAt},
                last_error = #{lastError}, updated_at = #{updatedAt}
            where id = #{id} and status <> 'PUBLISHED'
            """)
    int markFailed(
            @Param("id") Long id,
            @Param("retryCount") int retryCount,
            @Param("nextRetryAt") LocalDateTime nextRetryAt,
            @Param("lastError") String lastError,
            @Param("updatedAt") LocalDateTime updatedAt
    );
}
