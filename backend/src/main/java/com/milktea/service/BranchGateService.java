package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchStatus;
import com.milktea.repository.BranchRepository;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;

@Service
public class BranchGateService {

    private final BranchRepository branchRepository;

    /** 创建 BranchGateService 实例。 */
    public BranchGateService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    /** 顾客下单、选店列表：必须为营业中且未删除。 */
    public Branch requireOpenBranchForCustomer(Long branchId) {
        Branch b =
                branchRepository
                        .findByIdAndDeletedFalseAndStatus(branchId, BranchStatus.OPEN)
                        .orElseThrow(() -> ApiException.unprocessable("分店不存在或未营业"));
        return b;
    }

    /** 管理端 HQ 校验分店存在（可含停业店）。 */
    public Branch requireBranchForAdminHq(Long branchId) {
        return branchRepository
                .findByIdAndDeletedFalse(branchId)
                .orElseThrow(() -> ApiException.notFound("分店不存在"));
    }
}
