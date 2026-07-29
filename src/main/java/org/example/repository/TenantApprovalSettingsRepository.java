package org.example.repository;

import org.example.entity.TenantApprovalSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantApprovalSettingsRepository extends JpaRepository<TenantApprovalSettingsEntity, Long> {
}
