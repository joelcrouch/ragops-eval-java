package com.ragops.repository;

import com.ragops.domain.RagStrategy;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface RagStrategyRepository extends JpaRepository<RagStrategy, UUID> {

}
