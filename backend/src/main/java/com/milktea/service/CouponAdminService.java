package com.milktea.service;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponIssueChannel;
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
import java.util.List;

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
        offShelfSameChannelIfNeeded(c, null);
        couponRepository.save(c);
        return toDto(c);
    }

    @Transactional
    public AdminCouponDto update(long id, AdminCouponUpsertRequest req) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        apply(c, req);
        c.setUpdatedAt(Instant.now());
        offShelfSameChannelIfNeeded(c, id);
        couponRepository.save(c);
        return toDto(c);
    }

    @Transactional
    public AdminCouponDto patchStatus(long id, CouponShelfStatus status) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        c.setStatus(status);
        c.setUpdatedAt(Instant.now());
        if (status == CouponShelfStatus.ON_SHELF) {
            offShelfSameChannelIfNeeded(c, id);
        }
        couponRepository.save(c);
        return toDto(c);
    }

    private void apply(Coupon c, AdminCouponUpsertRequest req) {
        validateIssueChannel(req.issueChannel(), req.pointsRequired());
        c.setTitle(req.title().trim());
        c.setDeductAmount(req.deductAmount());
        c.setPointsRequired(req.pointsRequired());
        c.setValidUntil(req.validUntil());
        c.setListedAt(req.listedAt());
        c.setStatus(req.status());
        c.setIssueChannel(req.issueChannel());
    }

    /** R-12：同一发放渠道同时仅允许 1 张上架券 */
    private void offShelfSameChannelIfNeeded(Coupon target, Long excludeId) {
        if (target.getStatus() != CouponShelfStatus.ON_SHELF) {
            return;
        }
        CouponIssueChannel channel = target.getIssueChannel();
        if (channel == CouponIssueChannel.POINTS_MALL) {
            return;
        }
        List<Coupon> onShelf = couponRepository.findByIssueChannelAndStatus(channel, CouponShelfStatus.ON_SHELF);
        Instant now = Instant.now();
        for (Coupon other : onShelf) {
            if (excludeId != null && other.getId().equals(excludeId)) {
                continue;
            }
            other.setStatus(CouponShelfStatus.OFF_SHELF);
            other.setUpdatedAt(now);
        }
    }

    private static void validateIssueChannel(CouponIssueChannel channel, int pointsRequired) {
        if (channel == CouponIssueChannel.POINTS_MALL) {
            if (pointsRequired < 1) {
                throw ApiException.badRequest("积分商城兑换券所需积分须 ≥ 1");
            }
            return;
        }
        // 赠送渠道（新人/回流/生日）所需积分须为 0
        if (pointsRequired != 0) {
            throw ApiException.badRequest("赠送券所需积分须为 0");
        }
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
                c.getIssueChannel(),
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
