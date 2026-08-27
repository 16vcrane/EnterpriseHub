package com.enterprisehub.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.notification.domain.NotificationStatus;
import com.enterprisehub.notification.entity.NotificationEntity;
import com.enterprisehub.notification.mapper.NotificationMapper;
import com.enterprisehub.notification.vo.NotificationVo;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class NotificationApplicationService {

    private final NotificationMapper notificationMapper;
    private final StringRedisTemplate redisTemplate;

    public NotificationApplicationService(NotificationMapper notificationMapper, StringRedisTemplate redisTemplate) {
        this.notificationMapper = notificationMapper;
        this.redisTemplate = redisTemplate;
    }

    public PageResponse<NotificationVo> page(int page, int size, Long recipientId) {
        Page<NotificationEntity> result = notificationMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<NotificationEntity>()
                        .eq(NotificationEntity::getRecipientId, recipientId)
                        .orderByDesc(NotificationEntity::getCreatedAt)
                        .orderByDesc(NotificationEntity::getId)
        );
        return PageResponse.of(result.getRecords().stream().map(this::toVo).toList(), result.getTotal(), page, size);
    }

    @Transactional
    public void markRead(Long id, Long recipientId) {
        NotificationEntity notification = notificationMapper.selectById(id);
        if (notification == null || !recipientId.equals(notification.getRecipientId())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "notification not found");
        }
        if (notification.getStatus() == NotificationStatus.UNREAD) {
            notification.setStatus(NotificationStatus.READ);
            notification.setReadAt(LocalDateTime.now());
            notificationMapper.updateById(notification);
        }
        evictUnread(recipientId);
    }

    @Transactional
    public void markAllRead(Long recipientId) {
        notificationMapper.update(
                null,
                new LambdaUpdateWrapper<NotificationEntity>()
                        .eq(NotificationEntity::getRecipientId, recipientId)
                        .eq(NotificationEntity::getStatus, NotificationStatus.UNREAD)
                        .set(NotificationEntity::getStatus, NotificationStatus.READ)
                        .set(NotificationEntity::getReadAt, LocalDateTime.now())
        );
        evictUnread(recipientId);
    }

    @Transactional
    public void create(
            Long recipientId,
            String title,
            String content,
            String businessType,
            Long businessId
    ) {
        LocalDateTime now = LocalDateTime.now();
        NotificationEntity notification = new NotificationEntity();
        notification.setRecipientId(recipientId);
        notification.setChannel("IN_APP");
        notification.setTitle(title);
        notification.setContent(content);
        notification.setBusinessType(businessType);
        notification.setBusinessId(businessId);
        notification.setStatus(NotificationStatus.UNREAD);
        notification.setSentAt(now);
        notification.setCreatedAt(now);
        notificationMapper.insert(notification);
        evictUnread(recipientId);
    }

    public long unreadCount(Long recipientId) {
        String key = unreadKey(recipientId);
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return Long.parseLong(cached);
        }
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<NotificationEntity>()
                .eq(NotificationEntity::getRecipientId, recipientId)
                .eq(NotificationEntity::getStatus, NotificationStatus.UNREAD));
        long result = count == null ? 0L : count;
        redisTemplate.opsForValue().set(key, Long.toString(result), Duration.ofMinutes(10));
        return result;
    }

    private void evictUnread(Long recipientId) {
        redisTemplate.delete(unreadKey(recipientId));
    }

    private String unreadKey(Long recipientId) {
        return "eh:notify:unread:" + recipientId;
    }

    private NotificationVo toVo(NotificationEntity entity) {
        return new NotificationVo(
                entity.getId(),
                entity.getChannel(),
                entity.getTitle(),
                entity.getContent(),
                entity.getBusinessType(),
                entity.getBusinessId(),
                entity.getStatus(),
                entity.getSentAt(),
                entity.getReadAt(),
                entity.getCreatedAt()
        );
    }
}
