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

    public CouponAdminService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public PageResponse<AdminCouponDto> list(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "listedAt"));
        Page<Coupon> result = couponRepository.findAllByOrderByListedAtDesc(pr);
        return mapPage(result);
    }

    @Transactional
    public AdminCouponDto create(AdminCouponUpsertRequest req) {
        Coupon c = new Coupon();
        apply(c, req);
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        return toDto(c);
    }

    @Transactional
    public AdminCouponDto update(long id, AdminCouponUpsertRequest req) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        apply(c, req);
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        return toDto(c);
    }

    @Transactional
    public AdminCouponDto patchStatus(long id, CouponShelfStatus status) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        c.setStatus(status);
        c.setUpdatedAt(Instant.now());
        couponRepository.save(c);
        return toDto(c);
    }

    private static void apply(Coupon c, AdminCouponUpsertRequest req) {
        c.setTitle(req.title().trim());
        c.setDeductAmount(req.deductAmount());
        c.setPointsRequired(req.pointsRequired());
        c.setValidUntil(req.validUntil());
        c.setListedAt(req.listedAt());
        c.setStatus(req.status());
    }

    private static AdminCouponDto toDto(Coupon c) {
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

    private static int normalizePage(int page) {
        return Math.max(0, page);
    }

    private static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
