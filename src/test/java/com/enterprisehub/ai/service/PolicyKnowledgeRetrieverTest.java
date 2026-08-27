package com.enterprisehub.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PolicyKnowledgeRetrieverTest {

    private final PolicyKnowledgeRetriever retriever = new PolicyKnowledgeRetriever();

    @Test
    void retrievesApprovalPolicyForChineseAndEnglishQuestions() {
        assertThat(retriever.retrieve("审批流程有哪些限制？").sources()).isNotEmpty();
        assertThat(retriever.retrieve("What are the approval workflow rules?").sources()).isNotEmpty();
    }
}
