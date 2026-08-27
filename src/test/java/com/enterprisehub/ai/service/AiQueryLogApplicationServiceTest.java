package com.enterprisehub.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.enterprisehub.ai.config.AiProperties;
import com.enterprisehub.ai.domain.AiQueryType;
import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.entity.AiQueryLogEntity;
import com.enterprisehub.ai.mapper.AiQueryLogMapper;
import com.enterprisehub.ai.vo.AiSourceVo;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AiQueryLogApplicationServiceTest {

    @Test
    void sanitizesQuestionAnswerAndSourceReferencesBeforePersistence() {
        AiQueryLogMapper mapper = mock(AiQueryLogMapper.class);
        AiQueryLogApplicationService service = new AiQueryLogApplicationService(
                mapper,
                new AiQuestionSanitizer(),
                new ObjectMapper(),
                new AiProperties()
        );

        service.record(
                currentUser(),
                AiQueryType.KNOWLEDGE,
                "question token=secret-question",
                "KNOWLEDGE_RETRIEVED",
                null,
                "answer token=secret-answer",
                List.of(new AiSourceVo("ref token=secret-ref", "title", "excerpt token=secret-excerpt")),
                List.of(AiRiskFlag.NO_RELIABLE_SOURCE),
                12
        );

        ArgumentCaptor<AiQueryLogEntity> captured = ArgumentCaptor.forClass(AiQueryLogEntity.class);
        verify(mapper).insert(captured.capture());
        AiQueryLogEntity entity = captured.getValue();
        assertThat(entity.getQuestion()).doesNotContain("secret-question").contains("token=***");
        assertThat(entity.getAnswerText()).doesNotContain("secret-answer").contains("token=***");
        assertThat(entity.getSourceRefsJson())
                .doesNotContain("secret-ref", "secret-excerpt")
                .contains("token=***");
    }

    private CurrentUser currentUser() {
        return new CurrentUser(
                7L,
                "self-user",
                "Self User",
                3L,
                "Engineering",
                "session",
                DataScope.SELF,
                Set.of("ai:ask"),
                Set.of("USER")
        );
    }
}
