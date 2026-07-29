package org.example.controller;

import org.example.dto.ApprovalSettingsVO;
import org.example.dto.UpdateApprovalSettingsRequest;
import org.example.security.UserContext;
import org.example.service.ApprovalSettingsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final ApprovalSettingsService approvalSettingsService;

    public SettingsController(ApprovalSettingsService approvalSettingsService) {
        this.approvalSettingsService = approvalSettingsService;
    }

    @GetMapping("/approval")
    public ApprovalSettingsVO getApprovalSettings() {
        requireMainAccount();
        return approvalSettingsService.getCurrentTenantSettings();
    }

    @PutMapping("/approval")
    public ApprovalSettingsVO updateApprovalSettings(@RequestBody UpdateApprovalSettingsRequest request) {
        requireMainAccount();
        return approvalSettingsService.updateCurrentTenantSettings(request);
    }

    private static void requireMainAccount() {
        if (!"MAIN".equals(UserContext.getCurrentUser().getAccountType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅主账号可访问设置");
        }
    }
}
