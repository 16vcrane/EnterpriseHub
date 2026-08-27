package com.enterprisehub.notification.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.notification.entity.NotificationEntity;
import com.enterprisehub.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

class NotificationApplicationServiceTest {

    @Test
    void preventsReadingAnotherUsersNotification() {
        NotificationMapper notificationMapper = mock(NotificationMapper.class);
        NotificationEntity notification = new NotificationEntity();
        notification.setId(12L);
        notification.setRecipientId(9L);
        when(notificationMapper.selectById(12L)).thenReturn(notification);
        NotificationApplicationService service = new NotificationApplicationService(
                notificationMapper,
                mock(StringRedisTemplate.class)
        );

        assertThatThrownBy(() -> service.markRead(12L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("notification not found");
    }
}
