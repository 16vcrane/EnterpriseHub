package com.enterprisehub.export.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.common.persistence.BaseEntity;
import com.enterprisehub.export.domain.ExportTaskStatus;
import com.enterprisehub.export.domain.ExportType;
import java.time.LocalDateTime;

@TableName("export_task")
public class ExportTaskEntity extends BaseEntity {

    private String taskNo;
    private Long requesterId;
    private ExportType exportType;
    private ExportTaskStatus status;
    private String filterJson;
    private String fileName;
    private String objectKey;
    private String errorMessage;
    private LocalDateTime completedAt;

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public Long getRequesterId() { return requesterId; }
    public void setRequesterId(Long requesterId) { this.requesterId = requesterId; }
    public ExportType getExportType() { return exportType; }
    public void setExportType(ExportType exportType) { this.exportType = exportType; }
    public ExportTaskStatus getStatus() { return status; }
    public void setStatus(ExportTaskStatus status) { this.status = status; }
    public String getFilterJson() { return filterJson; }
    public void setFilterJson(String filterJson) { this.filterJson = filterJson; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
