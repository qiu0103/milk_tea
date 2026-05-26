package com.milktea.web;

import com.milktea.service.BranchManagementService;
import com.milktea.web.dto.BranchSummaryDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/branches")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerBranchesController {

    private final BranchManagementService branchManagementService;

    /** 创建 CustomerBranchesController 实例。 */
    public CustomerBranchesController(BranchManagementService branchManagementService) {
        this.branchManagementService = branchManagementService;
    }

    /** 营业中的分店列表（选店）；停业店不出现。 */
    @GetMapping
    public List<BranchSummaryDto> listOpenBranches() {
        return branchManagementService.listOpenForCustomer();
    }
}
