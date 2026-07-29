package org.example.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tenant_approval_settings")
public class TenantApprovalSettingsEntity {

    @Id
    @Column(name = "tenant_id")
    private Long tenantId;

    @Column(name = "sub_can_approve", nullable = false)
    private Boolean subCanApprove;

    @Column(name = "defect_main_required", nullable = false)
    private Boolean defectMainRequired;

    @Column(name = "defect_threshold", nullable = false, precision = 12, scale = 2)
    private BigDecimal defectThreshold;

    @Column(name = "reship_main_required", nullable = false)
    private Boolean reshipMainRequired;

    @Column(name = "reship_threshold", nullable = false, precision = 12, scale = 2)
    private BigDecimal reshipThreshold;

    @Column(name = "payment_main_required", nullable = false)
    private Boolean paymentMainRequired;

    @Column(name = "payment_threshold", nullable = false, precision = 12, scale = 2)
    private BigDecimal paymentThreshold;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public Boolean getSubCanApprove() {
        return subCanApprove;
    }

    public void setSubCanApprove(Boolean subCanApprove) {
        this.subCanApprove = subCanApprove;
    }

    public Boolean getDefectMainRequired() {
        return defectMainRequired;
    }

    public void setDefectMainRequired(Boolean defectMainRequired) {
        this.defectMainRequired = defectMainRequired;
    }

    public BigDecimal getDefectThreshold() {
        return defectThreshold;
    }

    public void setDefectThreshold(BigDecimal defectThreshold) {
        this.defectThreshold = defectThreshold;
    }

    public Boolean getReshipMainRequired() {
        return reshipMainRequired;
    }

    public void setReshipMainRequired(Boolean reshipMainRequired) {
        this.reshipMainRequired = reshipMainRequired;
    }

    public BigDecimal getReshipThreshold() {
        return reshipThreshold;
    }

    public void setReshipThreshold(BigDecimal reshipThreshold) {
        this.reshipThreshold = reshipThreshold;
    }

    public Boolean getPaymentMainRequired() {
        return paymentMainRequired;
    }

    public void setPaymentMainRequired(Boolean paymentMainRequired) {
        this.paymentMainRequired = paymentMainRequired;
    }

    public BigDecimal getPaymentThreshold() {
        return paymentThreshold;
    }

    public void setPaymentThreshold(BigDecimal paymentThreshold) {
        this.paymentThreshold = paymentThreshold;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
