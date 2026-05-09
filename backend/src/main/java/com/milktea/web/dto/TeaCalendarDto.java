package com.milktea.web.dto;

import java.util.List;

public record TeaCalendarDto(int year, int month, List<Integer> days) {
}
