package com.enterprisehub.business.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.business.domain.AssetStatus;
import com.enterprisehub.common.persistence.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;

@TableName("asset")
public class AssetEntity extends BaseEntity {

    private String assetNo;
    private String assetName;
    private String categoryCode;
    private String serialNo;
    private BigDecimal purchaseAmount;
    private LocalDate purchaseDate;
    private String location;
    private AssetStatus status;
    private Long custodianId;
    private Long departmentId;

    public String getAssetNo() { return assetNo; }
    public void setAssetNo(String assetNo) { this.assetNo = assetNo; }
    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }
    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }
    public String getSerialNo() { return serialNo; }
    public void setSerialNo(String serialNo) { this.serialNo = serialNo; }
    public BigDecimal getPurchaseAmount() { return purchaseAmount; }
    public void setPurchaseAmount(BigDecimal purchaseAmount) { this.purchaseAmount = purchaseAmount; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public AssetStatus getStatus() { return status; }
    public void setStatus(AssetStatus status) { this.status = status; }
    public Long getCustodianId() { return custodianId; }
    public void setCustodianId(Long custodianId) { this.custodianId = custodianId; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
}
