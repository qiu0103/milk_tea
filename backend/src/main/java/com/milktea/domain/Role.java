package com.milktea.domain;

public enum Role {
    CUSTOMER,
    /** 总部后台管理员（原 ADMIN 兼容迁移） */
    ADMIN_HQ,
    /** 分店后台账号 */
    ADMIN_BRANCH
}
