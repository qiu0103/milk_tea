package com.milktea.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * 兼容库中仍为 {@code ADMIN} 的旧数据（已与 {@link Role#ADMIN_HQ} 合并）。
 */
@Converter
public class RoleColumnConverter implements AttributeConverter<Role, String> {

    /** 转换databasecolumn。 */
    @Override
    public String convertToDatabaseColumn(Role attribute) {
        return attribute == null ? null : attribute.name();
    }

    /** 转换entityattribute。 */
    @Override
    public Role convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            /** 处理角色columnconverter的 IllegalArgumentException 逻辑。 */
            throw new IllegalArgumentException("Role column cannot be null/blank");
        }
        String v = dbData.strip();
        if ("ADMIN".equals(v)) {
            return Role.ADMIN_HQ;
        }
        return Role.valueOf(v);
    }
}
