package com.enterprisehub.application.vo;

import java.util.List;

public record ApplicationDetailVo(
        ApplicationVo application,
        List<AttachmentVo> attachments,
        List<ApprovalRecordVo> approvalRecords
) {
}
