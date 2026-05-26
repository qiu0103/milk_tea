package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.AuthService;
import com.milktea.web.dto.CustomerMeDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerProfileController {

    private final AuthService authService;

    /** 创建 CustomerProfileController 实例。 */
    public CustomerProfileController(AuthService authService) {
        this.authService = authService;
    }

    /** 处理顾客资料的 me 逻辑。 */
    @GetMapping("/me")
    public CustomerMeDto me(@AuthenticationPrincipal AuthUser user) {
        return authService.getCustomerMe(user);
    }
}
