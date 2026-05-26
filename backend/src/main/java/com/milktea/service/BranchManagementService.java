package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchStatus;
import com.milktea.repository.BranchRepository;
import com.milktea.web.dto.BranchAdminDto;
import com.milktea.web.dto.BranchCreateRequest;
import com.milktea.web.dto.BranchSummaryDto;
import com.milktea.web.dto.BranchUpdateRequest;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class BranchManagementService {

    private final BranchRepository branchRepository;
    private final BranchCatalogService branchCatalogService;

    /** 创建 BranchManagementService 实例。 */
    public BranchManagementService(BranchRepository branchRepository, BranchCatalogService branchCatalogService) {
        this.branchRepository = branchRepository;
        this.branchCatalogService = branchCatalogService;
    }

    /** 顾客选店列表 */
    public List<BranchSummaryDto> listOpenForCustomer() {
        return branchRepository.findByDeletedFalseAndStatusOrderBySortOrderAscIdAsc(BranchStatus.OPEN).stream()
                .map(b -> new BranchSummaryDto(b.getId(), b.getName(), b.getCode(), b.getAddress(), b.getPhone(), b.getStatus()))
                .toList();
    }

    /** 查询all管理端总部列表。 */
    public List<BranchAdminDto> listAllForAdminHq() {
        return branchRepository.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(this::toAdminDto)
                .toList();
    }

    /** 新建门店management。 */
    @Transactional
    public BranchAdminDto create(BranchCreateRequest req) {
        if (req.code() != null && !req.code().isBlank()) {
            branchRepository.findByCodeAndDeletedFalse(req.code()).ifPresent(b -> {
                throw ApiException.conflict("编码已占用");
            });
        }
        Instant now = Instant.now();
        /** 处理门店management的 Branch 逻辑。 */
        Branch b = new Branch();
        apply(b, req.name(), req.code(), req.address(), req.phone(), req.status(), req.sortOrder(), now);
        branchRepository.save(b);
        branchCatalogService.seedProductsForNewBranch(b);
        /** 转换为管理端DTO。 */
        return toAdminDto(b);
    }

    /** 更新门店management。 */
    @Transactional
    public BranchAdminDto update(Long id, BranchUpdateRequest req) {
        Branch b = branchRepository.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("分店不存在"));
        if (req.code() != null && !req.code().isBlank()) {
            branchRepository.findByCodeAndDeletedFalse(req.code()).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    throw ApiException.conflict("编码已占用");
                }
            });
        }
        Instant now = Instant.now();
        apply(b, req.name(), req.code(), req.address(), req.phone(), req.status(), req.sortOrder(), now);
        /** 转换为管理端DTO。 */
        return toAdminDto(b);
    }

    /** 软删除门店management。 */
    @Transactional
    public void softDelete(Long id) {
        Branch b = branchRepository.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("分店不存在"));
        b.setDeleted(true);
        b.setUpdatedAt(Instant.now());
    }

    /** 应用门店management。 */
    private void apply(
            Branch b,
            String name,
            String code,
            String address,
            String phone,
            BranchStatus status,
            int sortOrder,
            Instant now
    ) {
        b.setName(name.trim());
        String c = code == null || code.isBlank() ? null : code.trim();
        if ("".equals(c)) {
            c = null;
        }
        b.setCode(c);
        b.setAddress(address == null ? null : address.trim());
        b.setPhone(phone == null ? null : phone.trim());
        b.setStatus(status);
        b.setSortOrder(sortOrder);
        b.setUpdatedAt(now);
        if (b.getCreatedAt() == null) {
            b.setCreatedAt(now);
        }
    }

    /** 转换为管理端DTO。 */
    private BranchAdminDto toAdminDto(Branch b) {
        /** 处理门店management的 BranchAdminDto 逻辑。 */
        return new BranchAdminDto(
                b.getId(), b.getName(), b.getCode(), b.getAddress(), b.getPhone(), b.getStatus(), b.getSortOrder());
    }
}
