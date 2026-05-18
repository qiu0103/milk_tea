package com.milktea.security;

import com.milktea.domain.Role;

public record AuthUser(Long id, String username, Role role, Long branchId) {}
