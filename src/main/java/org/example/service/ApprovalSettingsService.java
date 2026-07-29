package org.example.service;

import org.example.dto.ApprovalSettingsVO;
import org.example.dto.UpdateApprovalSettingsRequest;
import org.example.entity.TenantApprovalSettingsEntity;
import org.example.repository.TenantApprovalSettingsRepository;
import org.example.security.UserContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ApprovalSettingsService {

    private final TenantApprovalSettingsRepository settingsRepository;

    public ApprovalSettingsService(TenantApprovalSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @Transactional
    public ApprovalSettingsVO getCurrentTenantSettings() {
        UserContext.LoginUser current = UserContext.getCurrentUser();
        return toVO(getOrCreate(current.getTenantId()));
    }

    @Transactional
    public ApprovalSettingsVO updateCurrentTenantSettings(UpdateApprovalSettingsRequest request) {
        requireMainAccount();
        UserContext.LoginUser current = UserContext.getCurrentUser();
        TenantApprovalSettingsEntity entity = getOrCreate(current.getTenantId());

        if (request.getSubCanApprove() != null) {
            entity.setSubCanApprove(request.getSubCanApprove());
        }
        if (request.getDefectMainRequired() != null) {
            entity.setDefectMainRequired(request.getDefectMainRequired());
        }
        if (request.getDefectThreshold() != null) {
            entity.setDefectThreshold(normalizeAmount(request.getDefectThreshold()));
        }
        if (request.getReshipMainRequired() != null) {
            entity.setReshipMainRequired(request.getReshipMainRequired());
        }
        if (request.getReshipThreshold() != null) {
            entity.setReshipThreshold(normalizeAmount(request.getReshipThreshold()));
        }
        if (request.getPaymentMainRequired() != null) {
            entity.setPaymentMainRequired(request.getPaymentMainRequired());
        }
        if (request.getPaymentThreshold() != null) {
            entity.setPaymentThreshold(normalizeAmount(request.getPaymentThreshold()));
        }

        return toVO(settingsRepository.save(entity));
    }

    /**
     * 供工单审批判断使用：读取租户设置（不存在则返回内存默认，不落库）。
     */
    @Transactional(readOnly = true)
    public TenantApprovalSettingsEntity getSettingsForTenant(Long tenantId) {
        return settingsRepository.findById(tenantId).orElseGet(() -> defaultSettings(tenantId));
    }

    /**
     * 该工单是否必须由主账号审批。
     * 瑕疵/补发看关联 SKU 金额；打款看打款金额。
     */
    public boolean requiresMainApproval(String ticketType, BigDecimal skuAmount, BigDecimal paymentAmount,
                                        TenantApprovalSettingsEntity settings) {
        // 未开启子账号自行审批时，一律需主账号审批
        if (settings == null || !Boolean.TRUE.equals(settings.getSubCanApprove())) {
            return true;
        }
        if ("瑕疵".equals(ticketType)) {
            if (!Boolean.TRUE.equals(settings.getDefectMainRequired())) {
                return false;
            }
            return exceeds(skuAmount, settings.getDefectThreshold());
        }
        if ("补发".equals(ticketType)) {
            if (!Boolean.TRUE.equals(settings.getReshipMainRequired())) {
                return false;
            }
            return exceeds(skuAmount, settings.getReshipThreshold());
        }
        if ("打款".equals(ticketType)) {
            if (!Boolean.TRUE.equals(settings.getPaymentMainRequired())) {
                return false;
            }
            return exceeds(paymentAmount, settings.getPaymentThreshold());
        }
        return true;
    }

    /**
     * 当前用户是否可审批该工单。
     */
    public boolean canCurrentUserApprove(String ticketType, BigDecimal skuAmount, BigDecimal paymentAmount,
                                         TenantApprovalSettingsEntity settings) {
        UserContext.LoginUser current = UserContext.getCurrentUser();
        if ("MAIN".equals(current.getAccountType())) {
            return true;
        }
        if (settings == null || !Boolean.TRUE.equals(settings.getSubCanApprove())) {
            return false;
        }
        return !requiresMainApproval(ticketType, skuAmount, paymentAmount, settings);
    }

    private TenantApprovalSettingsEntity getOrCreate(Long tenantId) {
        return settingsRepository.findById(tenantId).orElseGet(() -> {
            TenantApprovalSettingsEntity defaults = defaultSettings(tenantId);
            return settingsRepository.save(defaults);
        });
    }

    private static TenantApprovalSettingsEntity defaultSettings(Long tenantId) {
        TenantApprovalSettingsEntity e = new TenantApprovalSettingsEntity();
        e.setTenantId(tenantId);
        e.setSubCanApprove(false);
        e.setDefectMainRequired(true);
        e.setDefectThreshold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        e.setReshipMainRequired(true);
        e.setReshipThreshold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        e.setPaymentMainRequired(true);
        e.setPaymentThreshold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return e;
    }

    private static boolean exceeds(BigDecimal amount, BigDecimal threshold) {
        BigDecimal a = amount != null ? amount : BigDecimal.ZERO;
        BigDecimal t = threshold != null ? threshold : BigDecimal.ZERO;
        return a.compareTo(t) > 0;
    }

    private static BigDecimal normalizeAmount(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "金额阈值不能为负数");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static void requireMainAccount() {
        if (!"MAIN".equals(UserContext.getCurrentUser().getAccountType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅主账号可修改设置");
        }
    }

    private static ApprovalSettingsVO toVO(TenantApprovalSettingsEntity e) {
        ApprovalSettingsVO vo = new ApprovalSettingsVO();
        vo.setTenantId(e.getTenantId());
        vo.setSubCanApprove(Boolean.TRUE.equals(e.getSubCanApprove()));
        vo.setDefectMainRequired(Boolean.TRUE.equals(e.getDefectMainRequired()));
        vo.setDefectThreshold(e.getDefectThreshold());
        vo.setReshipMainRequired(Boolean.TRUE.equals(e.getReshipMainRequired()));
        vo.setReshipThreshold(e.getReshipThreshold());
        vo.setPaymentMainRequired(Boolean.TRUE.equals(e.getPaymentMainRequired()));
        vo.setPaymentThreshold(e.getPaymentThreshold());
        return vo;
    }
}
