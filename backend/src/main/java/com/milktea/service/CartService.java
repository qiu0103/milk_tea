package com.milktea.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.domain.Branch;
import com.milktea.domain.CartItem;
import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.Role;
import com.milktea.repository.CartItemRepository;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.AddCartItemRequest;
import com.milktea.web.dto.CartLineDto;
import com.milktea.web.dto.OptionSnapshotEntry;
import com.milktea.web.dto.UpdateCartItemQtyRequest;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final OrderService orderService;
    private final ProductService productService;
    private final BranchGateService branchGateService;
    private final ObjectMapper objectMapper;

    public CartService(
            CartItemRepository cartItemRepository,
            OrderService orderService,
            ProductService productService,
            BranchGateService branchGateService,
            ObjectMapper objectMapper
    ) {
        this.cartItemRepository = cartItemRepository;
        this.orderService = orderService;
        this.productService = productService;
        this.branchGateService = branchGateService;
        this.objectMapper = objectMapper;
    }

    public List<CartLineDto> listInCart(AuthUser user, Long branchId) {
        requireCustomer(user);
        Branch b = branchGateService.requireOpenBranchForCustomer(branchId);
        List<CartItemStatus> statuses = List.of(CartItemStatus.IN_CART, CartItemStatus.PENDING_PAYMENT);
        return cartItemRepository
                .findVisibleForCustomer(user.id(), b.getId(), statuses, OrderStatus.PENDING_PAYMENT).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public CartLineDto addItem(AuthUser user, AddCartItemRequest req) {
        requireCustomer(user);
        Branch b = branchGateService.requireOpenBranchForCustomer(req.branchId());
        Product p = productService.getSellableProductForBranchOrThrow(b.getId(), req.productId());
        String snapshotJson = orderService.validateOptionsAndSnapshotForProduct(p, req.selectedOptionValueIds());
        String json = normalizeOptionJson(req.selectedOptionValueIds());
        String label = labelsFromSnapshot(snapshotJson);

        Instant now = Instant.now();
        var existing =
                cartItemRepository.findByUserIdAndBranch_IdAndProductIdAndSelectedOptionValueIdsJsonAndStatusAndShopOrderIsNull(
                        user.id(), b.getId(), req.productId(), json, CartItemStatus.IN_CART);
        if (existing.isPresent()) {
            CartItem c = existing.get();
            int q = Math.min(99, c.getQuantity() + req.quantity());
            c.setQuantity(q);
            touchSnapshots(c, p, label);
            c.setUpdatedAt(now);
            cartItemRepository.save(c);
            return toDto(c);
        }

        CartItem row = new CartItem();
        row.setUserId(user.id());
        row.setBranch(b);
        row.setProductId(req.productId());
        row.setQuantity(req.quantity());
        row.setSelectedOptionValueIdsJson(json);
        row.setStatus(CartItemStatus.IN_CART);
        touchSnapshots(row, p, label);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        cartItemRepository.save(row);
        return toDto(row);
    }

    @Transactional
    public CartLineDto updateQuantity(AuthUser user, Long branchId, Long cartItemId, UpdateCartItemQtyRequest req) {
        requireCustomer(user);
        Branch b = branchGateService.requireOpenBranchForCustomer(branchId);
        CartItem c = cartItemRepository.findByIdAndUserIdAndBranch_Id(cartItemId, user.id(), b.getId())
                .orElseThrow(() -> ApiException.notFound("购物车项不存在"));
        if (c.getShopOrder() != null) {
            throw ApiException.conflict("该商品已关联待支付订单，请先完成支付后再修改");
        }
        if (c.getStatus() != CartItemStatus.IN_CART) {
            throw ApiException.conflict("只能修改购物车中的商品");
        }
        Product p = productService.getSellableProductForBranchOrThrow(b.getId(), c.getProductId());
        // 管理端重建规格后购物车可能仍存旧选项 ID：按下单同一规则尝试按文案修复
        List<Long> optIds = orderService.resolveAndRepairCartOptionIds(p, c);
        String snapshotJson = orderService.validateOptionsAndSnapshotForProduct(p, optIds);
        String label = labelsFromSnapshot(snapshotJson);

        c.setQuantity(req.quantity());
        touchSnapshots(c, p, label);
        c.setUpdatedAt(Instant.now());
        cartItemRepository.save(c);
        return toDto(c);
    }

    @Transactional
    public void remove(AuthUser user, Long branchId, Long cartItemId) {
        requireCustomer(user);
        Branch b = branchGateService.requireOpenBranchForCustomer(branchId);
        CartItem c = cartItemRepository.findByIdAndUserIdAndBranch_Id(cartItemId, user.id(), b.getId())
                .orElseThrow(() -> ApiException.notFound("购物车项不存在"));
        if (c.getShopOrder() != null) {
            throw ApiException.conflict("该商品已关联待支付订单，请先完成支付后再删除");
        }
        if (c.getStatus() != CartItemStatus.IN_CART) {
            throw ApiException.conflict("只能删除购物车中的商品");
        }
        cartItemRepository.delete(c);
    }

    private static void requireCustomer(AuthUser user) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可操作购物车");
        }
    }

    private CartLineDto toDto(CartItem c) {
        Long lockedOrderId = c.getShopOrder() != null ? c.getShopOrder().getId() : null;
        return new CartLineDto(
                c.getId(),
                c.getProductId(),
                c.getQuantity(),
                parseIds(c.getSelectedOptionValueIdsJson()),
                c.getProductNameSnapshot(),
                c.getUnitPriceSnapshot(),
                c.getImageUrlSnapshot(),
                c.getOptionsLabelSnapshot(),
                c.getStatus().name(),
                lockedOrderId
        );
    }

    private static void touchSnapshots(CartItem c, Product p, String optionsLabel) {
        c.setProductNameSnapshot(p.getName());
        c.setUnitPriceSnapshot(p.getPrice());
        c.setImageUrlSnapshot(p.getImageUrl());
        c.setOptionsLabelSnapshot(optionsLabel != null ? optionsLabel : "");
    }

    private String normalizeOptionJson(List<Long> ids) {
        try {
            List<Long> sorted = (ids == null ? List.<Long>of() : ids.stream()
                    .sorted(Comparator.nullsLast(Long::compareTo))
                    .toList());
            return objectMapper.writeValueAsString(sorted);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化购物车选项失败", e);
        }
    }

    private List<Long> parseIds(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("购物车选项数据无效");
        }
    }

    private String labelsFromSnapshot(String snapshotJson) {
        if (snapshotJson == null || snapshotJson.isBlank()) {
            return "";
        }
        try {
            List<OptionSnapshotEntry> list = objectMapper.readValue(snapshotJson, new TypeReference<>() {});
            return list.stream()
                    .map(e -> e.groupName() + "：" + e.valueLabel())
                    .collect(Collectors.joining(" · "));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("解析规格快照失败", e);
        }
    }
}
