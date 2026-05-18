package com.milktea.repository;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    Optional<Branch> findByIdAndDeletedFalse(Long id);

    Optional<Branch> findByCodeAndDeletedFalse(String code);

    List<Branch> findByDeletedFalseAndStatusOrderBySortOrderAscIdAsc(BranchStatus status);

    List<Branch> findByDeletedFalseOrderBySortOrderAscIdAsc();

    Optional<Branch> findByIdAndDeletedFalseAndStatus(Long id, BranchStatus status);
}
