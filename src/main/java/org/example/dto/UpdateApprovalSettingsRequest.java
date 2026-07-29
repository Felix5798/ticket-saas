package org.example.dto;

import java.math.BigDecimal;

public class UpdateApprovalSettingsRequest {

    private Boolean subCanApprove;
    private Boolean defectMainRequired;
    private BigDecimal defectThreshold;
    private Boolean reshipMainRequired;
    private BigDecimal reshipThreshold;
    private Boolean paymentMainRequired;
    private BigDecimal paymentThreshold;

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
}
