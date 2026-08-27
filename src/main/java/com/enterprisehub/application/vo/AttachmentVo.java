package com.enterprisehub.application.vo;

public record AttachmentVo(
        Long fileId,
        String fileKey,
        String fileName,
        String contentType,
        Long fileSize,
        String attachmentType
) {
}
