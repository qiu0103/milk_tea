package com.milktea.repository;

import com.milktea.domain.ProductTagDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProductTagDefinitionRepository extends JpaRepository<ProductTagDefinition, Long> {

    List<ProductTagDefinition> findAllByOrderByCategoryAscSortOrderAscIdAsc();

    List<ProductTagDefinition> findByIdIn(Collection<Long> ids);

    List<ProductTagDefinition> findByCodeIn(Collection<String> codes);

    boolean existsByCode(String code);
}
