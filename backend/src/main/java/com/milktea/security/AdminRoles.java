package com.milktea.security;

import com.milktea.domain.Role;

public final class AdminRoles {

    /** 创建 AdminRoles 实例。 */
    private AdminRoles() {}

    /** 判断是否headquarters。 */
    public static boolean isHeadquarters(Role role) {
        return role == Role.ADMIN_HQ;
    }

    /** 判断是否门店。 */
    public static boolean isBranch(Role role) {
        return role == Role.ADMIN_BRANCH;
    }
}
