package com.ragops.repository;

import com.ragops.domain.EvaluationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface EvaluationResultRepository extends JpaRepository<EvaluationResult, UUID> {
}
