package org.example.dto;

import java.math.BigDecimal;

public class ApprovalSettingsVO {

    private Long tenantId;
    /** 是否允许子账号自行审批（在未触发主账号审批阈值时） */
    private boolean subCanApprove;
    /** 瑕疵：true=金额大于阈值需主账号；false=不需要主账号审批 */
    private boolean defectMainRequired;
    private BigDecimal defectThreshold;
    private boolean reshipMainRequired;
    private BigDecimal reshipThreshold;
    private boolean paymentMainRequired;
    private BigDecimal paymentThreshold;

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public boolean isSubCanApprove() {
        return subCanApprove;
    }

    public void setSubCanApprove(boolean subCanApprove) {
        this.subCanApprove = subCanApprove;
    }

    public boolean isDefectMainRequired() {
        return defectMainRequired;
    }

    public void setDefectMainRequired(boolean defectMainRequired) {
        this.defectMainRequired = defectMainRequired;
    }

    public BigDecimal getDefectThreshold() {
        return defectThreshold;
    }

    public void setDefectThreshold(BigDecimal defectThreshold) {
        this.defectThreshold = defectThreshold;
    }

    public boolean isReshipMainRequired() {
        return reshipMainRequired;
    }

    public void setReshipMainRequired(boolean reshipMainRequired) {
        this.reshipMainRequired = reshipMainRequired;
    }

    public BigDecimal getReshipThreshold() {
        return reshipThreshold;
    }

    public void setReshipThreshold(BigDecimal reshipThreshold) {
        this.reshipThreshold = reshipThreshold;
    }

    public boolean isPaymentMainRequired() {
        return paymentMainRequired;
    }

    public void setPaymentMainRequired(boolean paymentMainRequired) {
        this.paymentMainRequired = paymentMainRequired;
    }

    public BigDecimal getPaymentThreshold() {
        return paymentThreshold;
    }

    public void setPaymentThreshold(BigDecimal paymentThreshold) {
        this.paymentThreshold = paymentThreshold;
    }
}
