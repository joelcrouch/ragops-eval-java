package com.ragops.repository;

import com.ragops.domain.GoldenDataset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface GoldenDatasetRepository extends JpaRepository<GoldenDataset, UUID> {
}
