package org.example.repository;

import org.example.entity.SkuEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkuRepository extends JpaRepository<SkuEntity, String> {
}
