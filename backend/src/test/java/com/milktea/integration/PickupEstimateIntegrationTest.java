package com.milktea.integration;

import com.milktea.MilkTeaApplication;
import com.milktea.domain.Branch;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchStatus;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.Role;
import com.milktea.domain.ShopOrder;
import com.milktea.domain.User;
import com.milktea.repository.BranchProductRepository;
import com.milktea.repository.BranchRepository;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.PointsExchangeRepository;
import com.milktea.repository.ProductRepository;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.repository.UserCouponRepository;
import com.milktea.repository.UserPointLogRepository;
import com.milktea.repository.UserPointRepository;
import com.milktea.repository.UserRepository;
import com.milktea.security.AuthUser;
import com.milktea.service.OrderService;
import com.milktea.web.dto.CreateOrderLineRequest;
import com.milktea.web.dto.CreateOrderRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 预估取餐时间：H2 全量 Spring 上下文，无 Redis 时走 MySQL 排队计算路径。
 */
@SpringBootTest(classes = MilkTeaApplication.class)
@ActiveProfiles("test")
class PickupEstimateIntegrationTest {

    private static final int PREP_SECONDS = 120;
    private static final BigDecimal UNIT_PRICE = new BigDecimal("12.00");

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ShopOrderRepository shopOrderRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private BranchProductRepository branchProductRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private UserPointRepository userPointRepository;

    @Autowired
    private UserPointLogRepository userPointLogRepository;

    @Autowired
    private UserCouponRepository userCouponRepository;

    @Autowired
    private PointsExchangeRepository pointsExchangeRepository;

    private User customer;
    private Product product;
    private Branch branch;
    private AuthUser customerAuth;
    private AuthUser branchAdminAuth;
    private AuthUser hqAdminAuth;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        shopOrderRepository.deleteAll();
        branchProductRepository.deleteAll();
        pointsExchangeRepository.deleteAll();
        userCouponRepository.deleteAll();
        userPointLogRepository.deleteAll();
        userPointRepository.deleteAll();
        userRepository.deleteAll();
        productRepository.deleteAll();
        branchRepository.deleteAll();

        customer = new User();
        customer.setUsername("pickup-u-" + UUID.randomUUID().toString().substring(0, 8));
        customer.setPasswordHash("test-hash");
        customer.setRole(Role.CUSTOMER);
        userRepository.save(customer);

        branch = new Branch();
        branch.setName("预估取餐测试店");
        branch.setStatus(BranchStatus.OPEN);
        branch.setSortOrder(0);
        branch.setDeleted(false);
        branchRepository.save(branch);

        product = new Product();
        product.setName("预估测商品");
        product.setPrice(UNIT_PRICE);
        product.setShelfStatus(ProductShelfStatus.ON_SHELF);
        product.setInventory(10_000);
        product.setDailyInventory(10_000);
        product.setPrepSeconds(PREP_SECONDS);
        product.setDeleted(false);
        productRepository.save(product);

        BranchProduct bp = new BranchProduct();
        bp.setBranch(branch);
        bp.setProduct(product);
        bp.setInventory(10_000);
        bp.setDailyInventory(10_000);
        bp.setSellableStatus(BranchSellable.ONLINE);
        branchProductRepository.save(bp);

        customerAuth = new AuthUser(customer.getId(), customer.getUsername(), Role.CUSTOMER, null);
        branchAdminAuth = new AuthUser(1L, "branch-admin", Role.ADMIN_BRANCH, branch.getId());
        hqAdminAuth = new AuthUser(2L, "hq-admin", Role.ADMIN_HQ, null);
    }

    @Test
    void createOrder_prepSecondsTotalSetBeforePay() {
        long orderId = createOrder(1);
        ShopOrder order = shopOrderRepository.findById(orderId).orElseThrow();
        assertEquals(PREP_SECONDS, order.getPrepSecondsTotal());
        assertNull(order.getEstimatedPickupAt());
    }

    @Test
    void singleOrderPay_estimateEqualsPaidAtPlusPrepSeconds() {
        long orderId = createOrder(1);
        orderService.payCore(customerAuth, orderId);

        ShopOrder order = shopOrderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PREPARING, order.getStatus());
        assertNotNull(order.getPaidAt());
        assertEquals(PREP_SECONDS, order.getPrepSecondsTotal());
        assertNotNull(order.getEstimatedPickupAt());

        Instant expected = order.getPaidAt().plusSeconds(PREP_SECONDS);
        assertEquals(expected, order.getEstimatedPickupAt());
    }

    @Test
    void sequentialOrders_secondOrderWaitsForFirst() throws InterruptedException {
        long firstId = createOrder(1);
        orderService.payCore(customerAuth, firstId);
        ShopOrder first = shopOrderRepository.findById(firstId).orElseThrow();

        Thread.sleep(5);
        long secondId = createOrder(2);
        orderService.payCore(customerAuth, secondId);
        ShopOrder second = shopOrderRepository.findById(secondId).orElseThrow();

        assertEquals(PREP_SECONDS, first.getPrepSecondsTotal());
        assertEquals(PREP_SECONDS * 2, second.getPrepSecondsTotal());

        Instant secondExpected = second.getPaidAt().plusSeconds(PREP_SECONDS + PREP_SECONDS * 2);
        assertEquals(secondExpected, second.getEstimatedPickupAt());
    }

    @Test
    void afterPickup_thirdOrderDoesNotWaitForCompletedOrder() throws InterruptedException {
        long firstId = createOrder(1);
        orderService.payCore(customerAuth, firstId);

        Thread.sleep(5);
        long secondId = createOrder(1);
        orderService.payCore(customerAuth, secondId);

        orderService.markPickedUp(branchAdminAuth, firstId);
        ShopOrder first = shopOrderRepository.findById(firstId).orElseThrow();
        assertEquals(OrderStatus.PICKED_UP, first.getStatus());

        Thread.sleep(5);
        long thirdId = createOrder(1);
        orderService.payCore(customerAuth, thirdId);
        ShopOrder third = shopOrderRepository.findById(thirdId).orElseThrow();

        Instant thirdExpected = third.getPaidAt().plusSeconds(PREP_SECONDS + PREP_SECONDS);
        assertEquals(thirdExpected, third.getEstimatedPickupAt());
    }

    @Test
    void orderDetail_exposesEstimatedPickupAndWaitMinutes() {
        long orderId = createOrder(1);
        orderService.payCore(customerAuth, orderId);

        var detail = orderService.getOrder(customerAuth, orderId);
        assertNotNull(detail.estimatedPickupAt());
        assertEquals(PREP_SECONDS, detail.prepSecondsTotal());
        assertNotNull(detail.estimatedWaitMinutes());
        assertEquals(2, detail.estimatedWaitMinutes());
    }

    @Test
    void hqAdmin_canMarkPickedUp() {
        long orderId = createOrder(1);
        orderService.payCore(customerAuth, orderId);

        orderService.markPickedUp(hqAdminAuth, orderId);

        ShopOrder order = shopOrderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PICKED_UP, order.getStatus());
        assertNotNull(order.getPickedUpAt());
    }

    @Test
    void pickedUpOrder_hasNoEstimatedWait() throws InterruptedException {
        long orderId = createOrder(1);
        orderService.payCore(customerAuth, orderId);
        orderService.markPickedUp(branchAdminAuth, orderId);

        var detail = orderService.getOrder(customerAuth, orderId);
        assertNotNull(detail.pickedUpAt());
        assertNull(detail.estimatedWaitMinutes());
    }

    private long createOrder(int quantity) {
        CreateOrderRequest req = new CreateOrderRequest(
                branch.getId(),
                List.of(new CreateOrderLineRequest(product.getId(), quantity, List.of()))
        );
        return orderService.createOrder(customerAuth, req).id();
    }
}
