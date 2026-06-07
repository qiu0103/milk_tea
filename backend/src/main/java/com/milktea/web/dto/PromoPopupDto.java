package com.milktea.web.dto;

import com.milktea.domain.PromoCampaign;

public record PromoPopupDto(
        boolean show,
        PromoCampaign campaign,
        PromoPopupCouponDto coupon
) {
    public static PromoPopupDto hidden() {
        return new PromoPopupDto(false, null, null);
    }

    public static PromoPopupDto show(PromoCampaign campaign, PromoPopupCouponDto coupon) {
        return new PromoPopupDto(true, campaign, coupon);
    }
}
