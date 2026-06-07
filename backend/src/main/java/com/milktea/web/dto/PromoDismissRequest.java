package com.milktea.web.dto;

import com.milktea.domain.PromoCampaign;
import jakarta.validation.constraints.NotNull;

public record PromoDismissRequest(@NotNull PromoCampaign campaign) {
}
