package com.milktea.service;

import com.milktea.domain.BranchProduct;
import com.milktea.repository.BranchProductRepository;
import com.milktea.security.AdminRoles;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.BranchProductPatchRequest;
import com.milktea.web.dto.BranchProductRowDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BranchProductAdminService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final BranchProductRepository branchProductRepository;
    private final BranchGateService branchGateService;

    /** 创建 BranchProductAdminService 实例。 */
    public BranchProductAdminService(
            BranchProductRepository branchProductRepository,
            BranchGateService branchGateService
    ) {
        this.branchProductRepository = branchProductRepository;
        this.branchGateService = branchGateService;
    }

    /** 网点账号查看本店库存分页 */
    @Transactional(readOnly = true)
    public PageResponse<BranchProductRowDto> listMyBranch(AuthUser viewer, int page, int size) {
        enforceBranchStaff(viewer);
        long bid = viewer.branchId();
        /** 查询internal列表。 */
        return listInternal(bid, page, size);
    }

    /** 总部指定分店 */
    @Transactional(readOnly = true)
    public PageResponse<BranchProductRowDto> listBranchForHq(AuthUser viewer, Long branchId, int page, int size) {
        if (!AdminRoles.isHeadquarters(viewer.role())) {
            throw ApiException.forbidden("无权限");
        }
        branchGateService.requireBranchForAdminHq(branchId);
        /** 查询internal列表。 */
        return listInternal(branchId, page, size);
    }

    /** 查询internal列表。 */
    private PageResponse<BranchProductRowDto> listInternal(long branchId, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(0, page), clampSize(size));
        Page<BranchProduct> bp = branchProductRepository.findByBranch_Id(branchId, pr);
        return new PageResponse<>(
                bp.getContent().stream().map(BranchProductRowDto::from).toList(),
                bp.getTotalElements(),
                bp.getNumber(),
                bp.getSize(),
                bp.getTotalPages(),
                bp.isLast());
    }

    /** 处理门店商品管理端的 patchMyBranch 逻辑。 */
    @Transactional
    public BranchProductRowDto patchMyBranch(AuthUser viewer, Long productId, BranchProductPatchRequest req) {
        enforceBranchStaff(viewer);
        /** 处理门店商品管理端的 patchInternal 逻辑。 */
        return patchInternal(viewer.branchId(), productId, req);
    }

    /** 处理门店商品管理端的 patchBranchForHq 逻辑。 */
    @Transactional
    public BranchProductRowDto patchBranchForHq(AuthUser viewer, Long branchId, Long productId, BranchProductPatchRequest req) {
        if (!AdminRoles.isHeadquarters(viewer.role())) {
            throw ApiException.forbidden("无权限");
        }
        branchGateService.requireBranchForAdminHq(branchId);
        /** 处理门店商品管理端的 patchInternal 逻辑。 */
        return patchInternal(branchId, productId, req);
    }

    /** 处理门店商品管理端的 patchInternal 逻辑。 */
    private BranchProductRowDto patchInternal(Long branchId, Long productId, BranchProductPatchRequest req) {
        BranchProduct row =
                branchProductRepository
                        .findByBranch_IdAndProduct_Id(branchId, productId)
                        .orElseThrow(() -> ApiException.notFound("该分店暂无此商品的库存档案"));
        row.setInventory(req.inventory());
        row.setDailyInventory(req.dailyInventory());
        row.setSellableStatus(req.sellableStatus());
        row.setUpdatedAt(java.time.Instant.now());
        return BranchProductRowDto.from(branchProductRepository.save(row));
    }

    /** 处理门店商品管理端的 enforceBranchStaff 逻辑。 */
    private static void enforceBranchStaff(AuthUser viewer) {
        if (!AdminRoles.isBranch(viewer.role()) || viewer.branchId() == null) {
            throw ApiException.forbidden("无权限");
        }
    }

    /** 处理门店商品管理端的 clampSize 逻辑。 */
    private static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
