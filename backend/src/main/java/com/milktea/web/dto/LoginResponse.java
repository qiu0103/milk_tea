package com.milktea.web.dto;

public record LoginResponse(String token, UserBriefDto user) {
}
