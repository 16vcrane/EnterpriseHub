package com.enterprisehub.ai.service;

import com.enterprisehub.ai.vo.AiSourceVo;
import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class PolicyKnowledgeRetriever implements KnowledgeRetriever {

    @Override
    public KnowledgeRetrievalResult retrieve(String question) {
        String normalized = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (containsAny(normalized, "审批", "approve", "approval", "reject")) {
            return new KnowledgeRetrievalResult(
                    "审批任务只能由被分配人员或已领取的角色处理；流程中的状态变更必须由审批服务完成。",
                    List.of(new AiSourceVo(
                            "TECH_SPEC.md#8.2",
                            "审批任务状态机",
                            "PENDING、CLAIMED、APPROVED、REJECTED 和 CANCELLED 的受限流转。"
                    ))
            );
        }
        if (containsAny(normalized, "申请", "流程", "application")) {
            return new KnowledgeRetrievalResult(
                    "申请从草稿提交后进入受控工作流，审批通过后才进入后续业务执行；状态变更需要乐观锁校验。",
                    List.of(new AiSourceVo(
                            "TECH_SPEC.md#8.1",
                            "申请状态机",
                            "申请状态包含 DRAFT、SUBMITTED、PROCESSING、APPROVED、COMPLETED、REJECTED 和 CANCELLED。"
                    ))
            );
        }
        if (containsAny(normalized, "资产", "asset")) {
            return new KnowledgeRetrievalResult(
                    "资产状态流转受状态机约束，报废后的资产不能恢复为可用状态。",
                    List.of(new AiSourceVo(
                            "TECH_SPEC.md#8.3",
                            "资产状态机",
                            "AVAILABLE、IN_USE、MAINTENANCE、TRANSFERRED 和 SCRAPPED 的受限流转。"
                    ))
            );
        }
        if (containsAny(normalized, "统计", "报表", "analytics")) {
            return new KnowledgeRetrievalResult(
                    "自然语言统计只会映射到服务端登记的固定查询代码，并始终按当前用户的数据范围执行。",
                    List.of(new AiSourceVo(
                            "TECH_SPEC.md#14.3",
                            "安全统计查询",
                            "统计使用 SafeQueryCode 和固定 SQL，不执行模型生成的 SQL。"
                    ))
            );
        }
        return null;
    }

    private boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) {
            if (value.contains(candidate)) {
                return true;
            }
        }
        return false;
    }
}
