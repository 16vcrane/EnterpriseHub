package com.enterprisehub.business.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.business.domain.AssetAction;
import java.time.LocalDateTime;

@TableName("asset_record")
public class AssetRecordEntity {

    @TableId
    private Long id;
    private Long assetId;
    private Long operatorId;
    private Long fromUserId;
    private Long toUserId;
    private Long fromDepartmentId;
    private Long toDepartmentId;
    private AssetAction action;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public Long getFromUserId() { return fromUserId; }
    public void setFromUserId(Long fromUserId) { this.fromUserId = fromUserId; }
    public Long getToUserId() { return toUserId; }
    public void setToUserId(Long toUserId) { this.toUserId = toUserId; }
    public Long getFromDepartmentId() { return fromDepartmentId; }
    public void setFromDepartmentId(Long fromDepartmentId) { this.fromDepartmentId = fromDepartmentId; }
    public Long getToDepartmentId() { return toDepartmentId; }
    public void setToDepartmentId(Long toDepartmentId) { this.toDepartmentId = toDepartmentId; }
    public AssetAction getAction() { return action; }
    public void setAction(AssetAction action) { this.action = action; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
