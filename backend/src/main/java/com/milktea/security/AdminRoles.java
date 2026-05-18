package com.milktea.security;

import com.milktea.domain.Role;

public final class AdminRoles {

    private AdminRoles() {}

    public static boolean isHeadquarters(Role role) {
        return role == Role.ADMIN_HQ;
    }

    public static boolean isBranch(Role role) {
        return role == Role.ADMIN_BRANCH;
    }
}
