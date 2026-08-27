package com.enterprisehub.security.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.common.persistence.BaseEntity;

@TableName("sys_dictionary")
public class DictionaryEntity extends BaseEntity {

    private String dictType;
    private String dictCode;
    private String dictLabel;
    private String dictValue;
    private Integer sortNo;
    private String status;

    public String getDictType() { return dictType; }
    public void setDictType(String dictType) { this.dictType = dictType; }
    public String getDictCode() { return dictCode; }
    public void setDictCode(String dictCode) { this.dictCode = dictCode; }
    public String getDictLabel() { return dictLabel; }
    public void setDictLabel(String dictLabel) { this.dictLabel = dictLabel; }
    public String getDictValue() { return dictValue; }
    public void setDictValue(String dictValue) { this.dictValue = dictValue; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
