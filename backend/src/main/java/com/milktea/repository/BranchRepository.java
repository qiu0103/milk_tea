package com.milktea.repository;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    /** 查找ID删除状态false。 */
    Optional<Branch> findByIdAndDeletedFalse(Long id);

    /** 查找code删除状态false。 */
    Optional<Branch> findByCodeAndDeletedFalse(String code);

    /** 查找删除状态false状态订单sort订单ascIDasc。 */
    List<Branch> findByDeletedFalseAndStatusOrderBySortOrderAscIdAsc(BranchStatus status);

    /** 查找删除状态false订单sort订单ascIDasc。 */
    List<Branch> findByDeletedFalseOrderBySortOrderAscIdAsc();

    /** 查找ID删除状态false状态。 */
    Optional<Branch> findByIdAndDeletedFalseAndStatus(Long id, BranchStatus status);
}
