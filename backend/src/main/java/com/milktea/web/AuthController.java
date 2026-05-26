package com.milktea.web;

import com.milktea.service.AuthService;
import com.milktea.web.dto.LoginRequest;
import com.milktea.web.dto.LoginResponse;
import com.milktea.web.dto.RegisterRequest;
import com.milktea.web.dto.UserBriefDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    /** 创建 AuthController 实例。 */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 注册认证。 */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserBriefDto register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    /** 处理认证的 login 逻辑。 */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }
}
