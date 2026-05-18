package com.milktea.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        /** 分店上下文；库存与购物车必须与此一致（服务端复核）。 */
        @NotNull Long branchId,
        @NotEmpty @Size(max = 50) @Valid List<CreateOrderLineRequest> lines
) {}

