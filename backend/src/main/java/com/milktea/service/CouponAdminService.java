package com.milktea.service;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.repository.CouponRepository;
import com.milktea.web.dto.AdminCouponDto;
import com.milktea.web.dto.AdminCouponUpsertRequest;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional(readOnly = true)
public class CouponAdminService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final CouponRepository couponRepository;

    /** 创建 CouponAdminService 实例。 */
    public CouponAdminService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    /** 查询优惠券管理端列表。 */
    public PageResponse<AdminCouponDto> list(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "listedAt"));
        Page<Coupon> result = couponRepository.findAllByOrderByListedAtDesc(pr);
        /** 映射分页。 */
        return mapPage(result);
    }

    /** 新建优惠券管理端。 */
    @Transactional
    public AdminCouponDto create(AdminCouponUpsertRequest req) {
        /** 处理优惠券管理端的 Coupon 逻辑。 */
        Coupon c = new Coupon();
        apply(c, req);
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        /** 转换为DTO。 */
        return toDto(c);
    }

    /** 更新优惠券管理端。 */
    @Transactional
    public AdminCouponDto update(long id, AdminCouponUpsertRequest req) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        apply(c, req);
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        /** 转换为DTO。 */
        return toDto(c);
    }

    /** 处理优惠券管理端的 patchStatus 逻辑。 */
    @Transactional
    public AdminCouponDto patchStatus(long id, CouponShelfStatus status) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        c.setStatus(status);
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        /** 转换为DTO。 */
        return toDto(c);
    }

    /** 应用优惠券管理端。 */
    private static void apply(Coupon c, AdminCouponUpsertRequest req) {
        c.setTitle(req.title().trim());
        c.setDeductAmount(req.deductAmount());
        c.setPointsRequired(req.pointsRequired());
        c.setValidUntil(req.validUntil());
        c.setListedAt(req.listedAt());
        c.setStatus(req.status());
    }

    /** 转换为DTO。 */
    private static AdminCouponDto toDto(Coupon c) {
        /** 处理优惠券管理端的 AdminCouponDto 逻辑。 */
        return new AdminCouponDto(
                c.getId(),
                c.getTitle(),
                c.getDeductAmount(),
                c.getPointsRequired(),
                c.getValidUntil(),
                c.getListedAt(),
                c.getStatus(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    /** 映射分页。 */
    private static PageResponse<AdminCouponDto> mapPage(Page<Coupon> page) {
        return new PageResponse<>(
                page.getContent().stream().map(CouponAdminService::toDto).toList(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    /** 规范化分页。 */
    private static int normalizePage(int page) {
        return Math.max(0, page);
    }

    /** 处理优惠券管理端的 clampSize 逻辑。 */
    private static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
