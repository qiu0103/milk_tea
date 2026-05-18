package com.milktea.web;

import com.milktea.service.BranchManagementService;
import com.milktea.service.BranchStaffAccountService;
import com.milktea.web.dto.BranchAccountCreateRequest;
import com.milktea.web.dto.BranchAccountResetPasswordRequest;
import com.milktea.web.dto.BranchAdminDto;
import com.milktea.web.dto.BranchCreateRequest;
import com.milktea.web.dto.BranchUpdateRequest;
import com.milktea.web.dto.UserBriefDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/branches")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminBranchController {

    private final BranchManagementService branchManagementService;
    private final BranchStaffAccountService branchStaffAccountService;

    public AdminBranchController(
            BranchManagementService branchManagementService,
            BranchStaffAccountService branchStaffAccountService
    ) {
        this.branchManagementService = branchManagementService;
        this.branchStaffAccountService = branchStaffAccountService;
    }

    @GetMapping
    public List<BranchAdminDto> list() {
        return branchManagementService.listAllForAdminHq();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchAdminDto create(@Valid @RequestBody BranchCreateRequest req) {
        return branchManagementService.create(req);
    }

    @PatchMapping("/{id}")
    public BranchAdminDto update(@PathVariable Long id, @Valid @RequestBody BranchUpdateRequest req) {
        return branchManagementService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        branchManagementService.softDelete(id);
    }

    @PostMapping("/{id}/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public UserBriefDto createAccount(@PathVariable Long id, @Valid @RequestBody BranchAccountCreateRequest req) {
        return branchStaffAccountService.createAccount(id, req);
    }

    @PostMapping("/{id}/accounts/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody BranchAccountResetPasswordRequest req) {
        branchStaffAccountService.resetPassword(id, req);
    }
}
