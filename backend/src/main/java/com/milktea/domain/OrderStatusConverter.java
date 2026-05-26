package com.milktea.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * 兼容旧库状态码：{@code COMPLETED} → {@link OrderStatus#PAID}，{@code PENDING} → {@link OrderStatus#PENDING_PAYMENT}。
 */
@Converter
public class OrderStatusConverter implements AttributeConverter<OrderStatus, String> {

    /** 转换databasecolumn。 */
    @Override
    public String convertToDatabaseColumn(OrderStatus attribute) {
        return attribute == null ? null : attribute.name();
    }

    /** 转换entityattribute。 */
    @Override
    public OrderStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        String raw = dbData.trim();
        if ("COMPLETED".equalsIgnoreCase(raw)) {
            return OrderStatus.PAID;
        }
        if ("PENDING".equalsIgnoreCase(raw)) {
            return OrderStatus.PENDING_PAYMENT;
        }
        return OrderStatus.valueOf(raw);
    }
}
