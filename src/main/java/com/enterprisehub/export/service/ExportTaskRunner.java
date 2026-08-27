package com.enterprisehub.export.service;

import com.enterprisehub.application.service.ApplicationApplicationService;
import com.enterprisehub.application.vo.ApplicationVo;
import com.enterprisehub.audit.service.AuditLogApplicationService;
import com.enterprisehub.audit.vo.AuditLogVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.export.domain.ExportTaskStatus;
import com.enterprisehub.export.domain.ExportType;
import com.enterprisehub.export.entity.ExportTaskEntity;
import com.enterprisehub.export.mapper.ExportTaskMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class ExportTaskRunner {

    private static final int PAGE_SIZE = 100;
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ExportTaskMapper exportTaskMapper;
    private final ApplicationApplicationService applicationService;
    private final AuditLogApplicationService auditLogService;
    private final ExportObjectStorageService objectStorageService;

    public ExportTaskRunner(
            ExportTaskMapper exportTaskMapper,
            ApplicationApplicationService applicationService,
            AuditLogApplicationService auditLogService,
            ExportObjectStorageService objectStorageService
    ) {
        this.exportTaskMapper = exportTaskMapper;
        this.applicationService = applicationService;
        this.auditLogService = auditLogService;
        this.objectStorageService = objectStorageService;
    }

    @Async("exportTaskExecutor")
    public void run(Long taskId, CurrentUser requester) {
        ExportTaskEntity task = exportTaskMapper.selectById(taskId);
        if (task == null || task.getStatus() != ExportTaskStatus.NEW) {
            return;
        }
        try {
            task.setStatus(ExportTaskStatus.RUNNING);
            task.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
            exportTaskMapper.updateById(task);
            String content = switch (task.getExportType()) {
                case APPLICATIONS -> applicationsCsv(requester);
                case AUDIT_LOGS -> auditLogsCsv(requester);
            };
            String fileName = task.getExportType().name().toLowerCase()
                    + "-" + FILE_TIME.format(LocalDateTime.now(ZoneOffset.UTC)) + ".csv";
            String objectKey = "exports/" + requester.id() + "/" + task.getTaskNo() + ".csv";
            objectStorageService.putCsv(objectKey, content);
            task.setStatus(ExportTaskStatus.SUCCEEDED);
            task.setFileName(fileName);
            task.setObjectKey(objectKey);
            task.setCompletedAt(LocalDateTime.now(ZoneOffset.UTC));
            task.setUpdatedAt(task.getCompletedAt());
            exportTaskMapper.updateById(task);
        } catch (Exception exception) {
            task.setStatus(ExportTaskStatus.FAILED);
            task.setErrorMessage(errorMessage(exception));
            task.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
            exportTaskMapper.updateById(task);
        }
    }

    private String applicationsCsv(CurrentUser requester) {
        StringBuilder csv = new StringBuilder("id,applicationNo,type,title,applicantId,departmentId,amount,currency,status,submittedAt,completedAt,createdAt\n");
        int page = 1;
        PageResponse<ApplicationVo> result;
        do {
            result = applicationService.page(page, PAGE_SIZE, null, null, null, null, requester);
            for (ApplicationVo item : result.records()) {
                csv.append(row(
                        item.id(), item.applicationNo(), item.type(), item.title(), item.applicantId(), item.departmentId(),
                        item.amount(), item.currency(), item.status(), item.submittedAt(), item.completedAt(), item.createdAt()
                ));
            }
            page++;
        } while ((long) (page - 1) * PAGE_SIZE < result.total());
        return csv.toString();
    }

    private String auditLogsCsv(CurrentUser requester) {
        StringBuilder csv = new StringBuilder("id,traceId,eventId,userId,username,operation,module,resourceType,resourceId,result,errorCode,createdAt\n");
        int page = 1;
        PageResponse<AuditLogVo> result;
        do {
            result = auditLogService.page(page, PAGE_SIZE, null, null, null, null, null, requester);
            for (AuditLogVo item : result.records()) {
                csv.append(row(
                        item.id(), item.traceId(), item.eventId(), item.userId(), item.username(), item.operation(),
                        item.module(), item.resourceType(), item.resourceId(), item.result(), item.errorCode(), item.createdAt()
                ));
            }
            page++;
        } while ((long) (page - 1) * PAGE_SIZE < result.total());
        return csv.toString();
    }

    private String row(Object... values) {
        StringBuilder row = new StringBuilder();
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                row.append(',');
            }
            String value = values[index] == null ? "" : values[index].toString();
            row.append('"').append(value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ")).append('"');
        }
        return row.append('\n').toString();
    }

    private String errorMessage(Exception exception) {
        String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
}
