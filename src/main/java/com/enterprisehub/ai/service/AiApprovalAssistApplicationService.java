package com.enterprisehub.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.ai.domain.AiModelTimeoutException;
import com.enterprisehub.ai.domain.AiQueryType;
import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.vo.AiApprovalAssistVo;
import com.enterprisehub.ai.vo.AiSourceVo;
import com.enterprisehub.application.entity.ApplicationAttachmentEntity;
import com.enterprisehub.application.entity.ApprovalRecordEntity;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.entity.FileObjectEntity;
import com.enterprisehub.application.mapper.ApplicationAttachmentMapper;
import com.enterprisehub.application.mapper.ApprovalRecordMapper;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.application.mapper.FileObjectMapper;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class AiApprovalAssistApplicationService {

    private final BusinessApplicationMapper applicationMapper;
    private final ApplicationAttachmentMapper attachmentMapper;
    private final FileObjectMapper fileObjectMapper;
    private final ApprovalRecordMapper approvalRecordMapper;
    private final DepartmentMapper departmentMapper;
    private final AiRateLimiter rateLimiter;
    private final AiGenerationGateway generationGateway;
    private final AiQueryLogApplicationService queryLogService;

    public AiApprovalAssistApplicationService(
            BusinessApplicationMapper applicationMapper,
            ApplicationAttachmentMapper attachmentMapper,
            FileObjectMapper fileObjectMapper,
            ApprovalRecordMapper approvalRecordMapper,
            DepartmentMapper departmentMapper,
            AiRateLimiter rateLimiter,
            AiGenerationGateway generationGateway,
            AiQueryLogApplicationService queryLogService
    ) {
        this.applicationMapper = applicationMapper;
        this.attachmentMapper = attachmentMapper;
        this.fileObjectMapper = fileObjectMapper;
        this.approvalRecordMapper = approvalRecordMapper;
        this.departmentMapper = departmentMapper;
        this.rateLimiter = rateLimiter;
        this.generationGateway = generationGateway;
        this.queryLogService = queryLogService;
    }

    public AiApprovalAssistVo assist(Long applicationId, CurrentUser currentUser, String traceId) {
        long startedAt = System.nanoTime();
        rateLimiter.check(currentUser.id());
        BusinessApplicationEntity application = requiredAccessible(applicationId, currentUser);
        List<ApplicationAttachmentEntity> attachments = attachmentMapper.selectList(
                new LambdaQueryWrapper<ApplicationAttachmentEntity>()
                        .eq(ApplicationAttachmentEntity::getApplicationId, applicationId)
                        .orderByAsc(ApplicationAttachmentEntity::getId)
        );
        Map<Long, FileObjectEntity> files = attachments.isEmpty()
                ? Map.of()
                : fileObjectMapper.selectBatchIds(attachments.stream().map(ApplicationAttachmentEntity::getFileId).toList())
                        .stream()
                        .collect(Collectors.toMap(FileObjectEntity::getId, Function.identity()));
        List<ApprovalRecordEntity> approvalRecords = approvalRecordMapper.selectByApplicationId(applicationId);
        List<AiRiskFlag> riskFlags = new ArrayList<>();
        List<String> riskHints = new ArrayList<>();
        if (attachments.isEmpty()) {
            riskFlags.add(AiRiskFlag.MISSING_ATTACHMENT);
            riskHints.add("申请未关联附件，请核验是否满足该业务类型的材料要求。");
        }
        if (application.getAmount() == null) {
            riskFlags.add(AiRiskFlag.MISSING_AMOUNT);
            riskHints.add("申请金额缺失，请确认金额字段和金额条件是否适用。");
        }
        if (approvalRecords.isEmpty()) {
            riskHints.add("当前没有历史审批记录，请结合流程节点和原始业务材料核验。");
        }
        List<AiSourceVo> sources = buildSources(application, attachments, files, approvalRecords);
        String fallbackSummary = summary(application, attachments.size(), approvalRecords.size());
        String summary;
        try {
            summary = generationGateway.generate(fallbackSummary);
        } catch (AiModelTimeoutException exception) {
            riskFlags.add(AiRiskFlag.MODEL_TIMEOUT);
            summary = "AI 服务暂时不可用。以下仅提供已核验的申请、附件元数据和审批记录来源。";
        }
        String suggestion = "建议由有权限的审批人员结合上述材料、流程规则和数据范围独立核验；该辅助分析不会改变审批状态。";
        String question = "审批辅助：申请 " + application.getApplicationNo();
        queryLogService.record(
                currentUser,
                AiQueryType.APPROVAL_ASSIST,
                question,
                "APPROVAL_ASSIST",
                null,
                summary,
                sources,
                riskFlags,
                elapsedMillis(startedAt)
        );
        return new AiApprovalAssistVo(
                summary,
                List.copyOf(riskHints),
                suggestion,
                sources,
                List.copyOf(riskFlags),
                traceId
        );
    }

    private BusinessApplicationEntity requiredAccessible(Long applicationId, CurrentUser currentUser) {
        BusinessApplicationEntity application = applicationMapper.selectById(applicationId);
        if (application == null || !canAccess(application, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "application not found");
        }
        return application;
    }

    private boolean canAccess(BusinessApplicationEntity application, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return true;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return currentUser.id().equals(application.getApplicantId());
        }
        return departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(application.getDepartmentId());
    }

    private List<AiSourceVo> buildSources(
            BusinessApplicationEntity application,
            List<ApplicationAttachmentEntity> attachments,
            Map<Long, FileObjectEntity> files,
            List<ApprovalRecordEntity> approvalRecords
    ) {
        List<AiSourceVo> sources = new ArrayList<>();
        sources.add(new AiSourceVo(
                "APPLICATION:" + application.getId(),
                application.getApplicationNo(),
                "业务类型=" + application.getType()
                        + "，状态=" + application.getStatus()
                        + "，金额=" + amountText(application.getAmount(), application.getCurrency())
        ));
        attachments.stream()
                .map(link -> files.get(link.getFileId()))
                .filter(java.util.Objects::nonNull)
                .limit(10)
                .forEach(file -> sources.add(new AiSourceVo(
                        "FILE:" + file.getId(),
                        file.getFileName(),
                        "附件元数据：类型=" + file.getContentType() + "，大小=" + file.getFileSize()
                )));
        approvalRecords.stream()
                .limit(10)
                .forEach(record -> sources.add(new AiSourceVo(
                        "APPROVAL_RECORD:" + record.getId(),
                        record.getAction().name(),
                        "审批状态变化：" + record.getBeforeStatus() + " -> " + record.getAfterStatus()
                )));
        return List.copyOf(sources);
    }

    private String summary(BusinessApplicationEntity application, int attachmentCount, int approvalRecordCount) {
        return "申请 " + application.getApplicationNo()
                + "，业务类型为 " + application.getType()
                + "，标题为“" + application.getTitle()
                + "”，当前状态为 " + application.getStatus()
                + "，金额为 " + amountText(application.getAmount(), application.getCurrency())
                + "。已检索到 " + attachmentCount + " 个附件元数据和 " + approvalRecordCount + " 条审批记录。";
    }

    private String amountText(BigDecimal amount, String currency) {
        return amount == null ? "未填写" : amount.toPlainString() + " " + (currency == null ? "" : currency);
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
