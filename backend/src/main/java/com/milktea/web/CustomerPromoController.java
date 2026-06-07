package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.promo.PromoGiftService;
import com.milktea.web.dto.PromoClaimRequest;
import com.milktea.web.dto.PromoClaimResponse;
import com.milktea.web.dto.PromoDismissRequest;
import com.milktea.web.dto.PromoPopupDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer/promo")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerPromoController {

    private final PromoGiftService promoGiftService;

    public CustomerPromoController(PromoGiftService promoGiftService) {
        this.promoGiftService = promoGiftService;
    }

    @GetMapping("/popup")
    public PromoPopupDto popup(@AuthenticationPrincipal AuthUser user) {
        return promoGiftService.checkPopup(user);
    }

    @PostMapping("/claim")
    public PromoClaimResponse claim(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody PromoClaimRequest body
    ) {
        return promoGiftService.claim(user, body.campaign());
    }

    @PostMapping("/dismiss")
    public ResponseEntity<Void> dismiss(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody PromoDismissRequest body
    ) {
        promoGiftService.dismiss(user, body.campaign());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
