package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.repository.BranchRepository;
import com.milktea.repository.UserRepository;
import com.milktea.web.dto.BranchAccountCreateRequest;
import com.milktea.web.dto.BranchAccountResetPasswordRequest;
import com.milktea.web.dto.UserBriefDto;
import com.milktea.web.error.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BranchStaffAccountService {

    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** 创建 BranchStaffAccountService 实例。 */
    public BranchStaffAccountService(
            BranchRepository branchRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 新建账号。 */
    @Transactional
    public UserBriefDto createAccount(Long branchId, BranchAccountCreateRequest req) {
        Branch branch = branchRepository.findByIdAndDeletedFalse(branchId).orElseThrow(() -> ApiException.notFound("分店不存在"));
        if (userRepository.existsByUsername(req.username())) {
            throw ApiException.conflict("用户名已存在");
        }
        userRepository.findFirstByRoleAndBranch_Id(Role.ADMIN_BRANCH, branchId).ifPresent(u -> {
            throw ApiException.conflict("该网点已绑定账号");
        });

        /** 处理门店员工账号的 User 逻辑。 */
        User u = new User();
        u.setUsername(req.username());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRole(Role.ADMIN_BRANCH);
        u.setBranch(branch);
        userRepository.save(u);
        /** 处理门店员工账号的 UserBriefDto 逻辑。 */
        return new UserBriefDto(u.getId(), u.getUsername(), u.getRole().name(), branch.getId());
    }

    /** 重置密码。 */
    @Transactional
    public void resetPassword(Long branchId, BranchAccountResetPasswordRequest req) {
        userRepository
                .findFirstByRoleAndBranch_Id(Role.ADMIN_BRANCH, branchId)
                .ifPresentOrElse(
                        u -> {
                            u.setPasswordHash(passwordEncoder.encode(req.password()));
                            userRepository.save(u);
                        },
                        () -> {
                            throw ApiException.notFound("该网点暂无账号");
                        });
    }
}
