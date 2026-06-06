package com.milktea.integration;

import com.milktea.MilkTeaApplication;
import com.milktea.domain.Branch;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.BranchStatus;
import com.milktea.domain.Coupon;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponStatus;
import com.milktea.domain.UserPoint;
import com.milktea.repository.BranchProductRepository;
import com.milktea.repository.BranchRepository;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.CouponRepository;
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
import com.milktea.web.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单优惠券结算并发：同券双单、带券支付幂等、退单恢复。
 */
@SpringBootTest(classes = MilkTeaApplication.class)
@ActiveProfiles("test")
class CouponConcurrencyIntegrationTest {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("10.99");
    private static final BigDecimal COUPON_DEDUCT = new BigDecimal("5.00");
    private static final int POINTS_WITH_COUPON = 5;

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
    private CouponRepository couponRepository;

    @Autowired
    private PointsExchangeRepository pointsExchangeRepository;

    private User customer;
    private Product product;
    private Branch branch;
    private AuthUser auth;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        shopOrderRepository.deleteAll();
        branchProductRepository.deleteAll();
        pointsExchangeRepository.deleteAll();
        userCouponRepository.deleteAll();
        couponRepository.deleteAll();
        userPointLogRepository.deleteAll();
        userPointRepository.deleteAll();
        userRepository.deleteAll();
        productRepository.deleteAll();
        branchRepository.deleteAll();

        customer = new User();
        customer.setUsername("u-" + UUID.randomUUID().toString().substring(0, 8));
        customer.setPasswordHash("test-hash");
        customer.setRole(Role.CUSTOMER);
        userRepository.save(customer);

        branch = new Branch();
        branch.setName("券并发测分店");
        branch.setStatus(BranchStatus.OPEN);
        branch.setSortOrder(0);
        branch.setDeleted(false);
        branchRepository.save(branch);

        product = new Product();
        product.setName("券并发测");
        product.setPrice(UNIT_PRICE);
        product.setShelfStatus(ProductShelfStatus.ON_SHELF);
        product.setInventory(10_000);
        product.setDailyInventory(10_000);
        product.setDeleted(false);
        productRepository.save(product);

        BranchProduct bp = new BranchProduct();
        bp.setBranch(branch);
        bp.setProduct(product);
        bp.setInventory(10_000);
        bp.setDailyInventory(10_000);
        bp.setSellableStatus(BranchSellable.ONLINE);
        branchProductRepository.save(bp);

        auth = new AuthUser(customer.getId(), customer.getUsername(), Role.CUSTOMER, null);
    }

    @Test
    void concurrentPay_sameCouponTwoOrders_oneSucceedsOneConflict() throws Exception {
        UserCoupon uc = createUnusedCoupon(COUPON_DEDUCT);
        long orderA = createPendingOrder();
        long orderB = createPendingOrder();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch gate = new CountDownLatch(1);
        Future<?> payA = pool.submit(() -> {
            gate.await();
            orderService.pay(auth, orderA, uc.getId());
            return null;
        });
        Future<?> payB = pool.submit(() -> {
            gate.await();
            orderService.pay(auth, orderB, uc.getId());
            return null;
        });
        gate.countDown();

        int successes = 0;
        int conflicts = 0;
        for (Future<?> f : List.of(payA, payB)) {
            try {
                f.get(60, TimeUnit.SECONDS);
                successes++;
            } catch (ExecutionException ex) {
                if (ex.getCause() instanceof ApiException api
                        && api.getStatus() == HttpStatus.CONFLICT) {
                    conflicts++;
                } else {
                    throw ex;
                }
            }
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1, successes);
        assertEquals(1, conflicts);

        UserCoupon fresh = userCouponRepository.findById(uc.getId()).orElseThrow();
        assertEquals(UserCouponStatus.USED, fresh.getStatus());
        assertNotNull(fresh.getUsedOrderId());
        assertTrue(
                shopOrderRepository.findById(orderA).orElseThrow().getStatus() == OrderStatus.PREPARING
                        || shopOrderRepository.findById(orderB).orElseThrow().getStatus() == OrderStatus.PREPARING
        );
    }

    @Test
    void concurrentPay_sameOrderWithCoupon_onlyAddsPointsOnce() throws Exception {
        UserCoupon uc = createUnusedCoupon(COUPON_DEDUCT);
        long orderId = createPendingOrder();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch gate = new CountDownLatch(1);
        Future<?> a = pool.submit(() -> {
            gate.await();
            orderService.pay(auth, orderId, uc.getId());
            return null;
        });
        Future<?> b = pool.submit(() -> {
            gate.await();
            orderService.pay(auth, orderId, uc.getId());
            return null;
        });
        gate.countDown();
        a.get(60, TimeUnit.SECONDS);
        b.get(60, TimeUnit.SECONDS);
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(POINTS_WITH_COUPON, totalPointsOf(customer.getId()));
        assertEquals(OrderStatus.PREPARING, shopOrderRepository.findById(orderId).orElseThrow().getStatus());
        assertEquals(UserCouponStatus.USED, userCouponRepository.findById(uc.getId()).orElseThrow().getStatus());
    }

    @Test
    void payWithCoupon_thenCancel_restoresCouponToUnused() {
        UserCoupon uc = createUnusedCoupon(COUPON_DEDUCT);
        long orderId = createPendingOrder();

        orderService.pay(auth, orderId, uc.getId());
        assertEquals(POINTS_WITH_COUPON, totalPointsOf(customer.getId()));

        orderService.cancelPaidOrderWithinWindow(auth, orderId);

        UserCoupon fresh = userCouponRepository.findById(uc.getId()).orElseThrow();
        assertEquals(UserCouponStatus.UNUSED, fresh.getStatus());
        assertNull(fresh.getUsedOrderId());
        assertEquals(0, totalPointsOf(customer.getId()));
        assertEquals(OrderStatus.USER_CANCELLED_AFTER_PAY, shopOrderRepository.findById(orderId).orElseThrow().getStatus());
    }

    private long createPendingOrder() {
        CreateOrderRequest req = new CreateOrderRequest(
                branch.getId(),
                List.of(new CreateOrderLineRequest(product.getId(), 1, List.of()))
        );
        return orderService.createOrder(auth, req).id();
    }

    private UserCoupon createUnusedCoupon(BigDecimal deduct) {
        Coupon coupon = new Coupon();
        coupon.setTitle("并发测试券");
        coupon.setDeductAmount(deduct);
        coupon.setPointsRequired(0);
        coupon.setValidUntil(LocalDate.now().plusDays(30));
        coupon.setStatus(CouponShelfStatus.ON_SHELF);
        couponRepository.save(coupon);

        UserCoupon uc = new UserCoupon();
        uc.setUser(customer);
        uc.setCoupon(coupon);
        uc.setStatus(UserCouponStatus.UNUSED);
        uc.setDeductAmountSnapshot(deduct);
        uc.setValidUntilSnapshot(coupon.getValidUntil());
        uc.setObtainedAt(Instant.now());
        return userCouponRepository.save(uc);
    }

    private int totalPointsOf(Long userId) {
        return userPointRepository.findById(userId).map(UserPoint::getTotalPoints).orElse(0);
    }
}
