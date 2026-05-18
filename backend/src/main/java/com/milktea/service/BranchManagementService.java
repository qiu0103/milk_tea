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

    public List<BranchAdminDto> listAllForAdminHq() {
        return branchRepository.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(this::toAdminDto)
                .toList();
    }

    @Transactional
    public BranchAdminDto create(BranchCreateRequest req) {
        if (req.code() != null && !req.code().isBlank()) {
            branchRepository.findByCodeAndDeletedFalse(req.code()).ifPresent(b -> {
                throw ApiException.conflict("编码已占用");
            });
        }
        Instant now = Instant.now();
        Branch b = new Branch();
        apply(b, req.name(), req.code(), req.address(), req.phone(), req.status(), req.sortOrder(), now);
        branchRepository.save(b);
        branchCatalogService.seedProductsForNewBranch(b);
        return toAdminDto(b);
    }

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
        return toAdminDto(b);
    }

    @Transactional
    public void softDelete(Long id) {
        Branch b = branchRepository.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("分店不存在"));
        b.setDeleted(true);
        b.setUpdatedAt(Instant.now());
    }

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

    private BranchAdminDto toAdminDto(Branch b) {
        return new BranchAdminDto(
                b.getId(), b.getName(), b.getCode(), b.getAddress(), b.getPhone(), b.getStatus(), b.getSortOrder());
    }
}
