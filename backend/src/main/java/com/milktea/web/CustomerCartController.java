package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.CartService;
import com.milktea.web.dto.AddCartItemRequest;
import com.milktea.web.dto.CartLineDto;
import com.milktea.web.dto.UpdateCartItemQtyRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerCartController {

    private final CartService cartService;

    /** 创建 CustomerCartController 实例。 */
    public CustomerCartController(CartService cartService) {
        this.cartService = cartService;
    }

    /** 查询顾客购物车列表。 */
    @GetMapping
    public List<CartLineDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId
    ) {
        return cartService.listInCart(user, branchId);
    }

    /** 添加顾客购物车。 */
    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartLineDto add(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody AddCartItemRequest req
    ) {
        return cartService.addItem(user, req);
    }

    /** 更新qty。 */
    @PatchMapping("/items/{id}")
    public CartLineDto updateQty(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCartItemQtyRequest req
    ) {
        return cartService.updateQuantity(user, branchId, id, req);
    }

    /** 移除顾客购物车。 */
    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId,
            @PathVariable Long id
    ) {
        cartService.remove(user, branchId, id);
    }
}
