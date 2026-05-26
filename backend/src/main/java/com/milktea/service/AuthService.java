package com.milktea.service;

import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.repository.UserRepository;
import com.milktea.security.AuthUser;
import com.milktea.security.JwtService;
import com.milktea.web.dto.CustomerMeDto;
import com.milktea.web.dto.LoginRequest;
import com.milktea.web.dto.LoginResponse;
import com.milktea.web.dto.RegisterRequest;
import com.milktea.web.dto.UserBriefDto;
import com.milktea.web.error.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserPointService userPointService;

    /** 创建 AuthService 实例。 */
    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserPointService userPointService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userPointService = userPointService;
    }

    /** 注册认证。 */
    @Transactional
    public UserBriefDto register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.username())) {
            throw ApiException.conflict("用户名已存在");
        }
        /** 处理认证的 User 逻辑。 */
        User u = new User();
        u.setUsername(req.username());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRole(Role.CUSTOMER);
        userRepository.save(u);
        userPointService.initializeForNewUser(u.getId());
        /** 处理认证的 UserBriefDto 逻辑。 */
        return new UserBriefDto(u.getId(), u.getUsername(), u.getRole().name(), null);
    }

    /** 处理认证的 login 逻辑。 */
    public LoginResponse login(LoginRequest req) {
        User u = userRepository.findFetchedForLogin(req.username())
                .orElseThrow(() -> ApiException.badRequest("用户名或密码错误"));
        if (!passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            throw ApiException.badRequest("用户名或密码错误");
        }
        if (u.getRole() == Role.ADMIN_BRANCH && u.getBranch() == null) {
            throw ApiException.forbidden("网点账号未绑定分店");
        }
        Long branchId =
                u.getBranch() != null ? u.getBranch().getId() : null;
        String token =
                jwtService.createToken(u.getId(), u.getUsername(), u.getRole().name(), branchId);
        UserBriefDto brief =
                /** 处理认证的 UserBriefDto 逻辑。 */
                new UserBriefDto(u.getId(), u.getUsername(), u.getRole().name(), branchId);
        /** 处理认证的 LoginResponse 逻辑。 */
        return new LoginResponse(token, brief);
    }

    /** 获取顾客me。 */
    @Transactional
    public CustomerMeDto getCustomerMe(AuthUser auth) {
        User u = userRepository.findById(auth.id())
                .orElseThrow(() -> ApiException.notFound("用户不存在"));
        int pts = userPointService.getTotalPointsOrMigrate(u.getId());
        /** 处理认证的 CustomerMeDto 逻辑。 */
        return new CustomerMeDto(u.getUsername(), u.getRole().name(), pts);
    }
}
