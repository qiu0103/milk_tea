package com.milktea.integration;

import com.milktea.MilkTeaApplication;
import com.milktea.domain.Branch;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.BranchStatus;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.domain.UserPoint;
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
import java.util.ArrayList;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 消费积分与支付并发：使用内存 H2 + 全量 Spring 上下文，验证
 * {@link com.milktea.service.OrderService#payCore} 在并发下的积分累计与幂等行为。
 */
@SpringBootTest(classes = MilkTeaApplication.class)
@ActiveProfiles("test")
class PointsConcurrencyIntegrationTest {

    /** 每笔订单一行商品时的单价；向零截断后每笔贡献 {@link #POINTS_PER_ORDER} 分。 */
    private static final BigDecimal UNIT_PRICE = new BigDecimal("10.99");
    private static final int POINTS_PER_ORDER = 10;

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
    private AuthUser auth;

    /**
     * 每轮测试前清空业务表并重建一名顾客、一件可售商品及 {@link AuthUser}，
     * 避免用例之间数据串扰。
     */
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
        customer.setUsername("u-" + UUID.randomUUID().toString().substring(0, 8));
        customer.setPasswordHash("test-hash");
        customer.setRole(Role.CUSTOMER);
        userRepository.save(customer);

        branch = new Branch();
        branch.setName("测试分店");
        branch.setStatus(BranchStatus.OPEN);
        branch.setSortOrder(0);
        branch.setDeleted(false);
        branchRepository.save(branch);

        product = new Product();
        product.setName("积分并发测");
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

    /**
     * 多笔不同待支付订单在同一时刻并发支付：积分应等于各笔应付「向零截断」之和，
     * 且每笔订单终态均为已支付（无退单场景）。
     * 多人同时
     */
    @Test
    void concurrentPays_multipleOrders_pointsEqualsSumOfTruncTotals() throws Exception {
        int n = 32;
        List<Long> orderIds = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            CreateOrderRequest req = new CreateOrderRequest(
                    branch.getId(),
                    List.of(new CreateOrderLineRequest(product.getId(), 1, List.of()))
            );
            orderIds.add(orderService.createOrder(auth, req).id());
        }

        assertEquals(0, totalPointsOf(customer.getId()));

        payAllSameTime(auth, orderIds);

        assertEquals(n * POINTS_PER_ORDER, totalPointsOf(customer.getId()));
        for (Long id : orderIds) {
            assertEquals(OrderStatus.PREPARING, shopOrderRepository.findById(id).orElseThrow().getStatus());
        }
    }

    /**
     * 同一笔订单上两次并发支付：仅应经历一次「待支付→已支付」并成功加分一次，
     * 另一次走幂等路径，总积分仍为单笔应得积分。
     * 一人多次
     */
    @Test
    void concurrentPays_sameOrder_twice_onlyAddsPointsOnce() throws Exception {
        CreateOrderRequest req = new CreateOrderRequest(
                branch.getId(),
                List.of(new CreateOrderLineRequest(product.getId(), 1, List.of()))
        );
        long orderId = orderService.createOrder(auth, req).id();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch gate = new CountDownLatch(1);
        Future<?> a = pool.submit(() -> {
            gate.await();
            orderService.payCore(auth, orderId);
            return null;
        });
        Future<?> b = pool.submit(() -> {
            gate.await();
            orderService.payCore(auth, orderId);
            return null;
        });
        gate.countDown();
        a.get(60, TimeUnit.SECONDS);
        b.get(60, TimeUnit.SECONDS);
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(POINTS_PER_ORDER, totalPointsOf(customer.getId()));
        assertEquals(OrderStatus.PREPARING, shopOrderRepository.findById(orderId).orElseThrow().getStatus());
    }

    /**
     * 用 {@link CountDownLatch} 让所有支付线程在同一时刻之后调用 {@code pay}，以放大并发重叠。
     */
    private void payAllSameTime(AuthUser user, List<Long> orderIds)
            throws InterruptedException, ExecutionException, TimeoutException {
        int threads = Math.min(16, orderIds.size());
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch gate = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>(orderIds.size());
        for (Long oid : orderIds) {
            futures.add(pool.submit(() -> {
                gate.await();
                orderService.payCore(user, oid);
                return null;
            }));
        }
        gate.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
    }

    private int totalPointsOf(Long userId) {
        return userPointRepository.findById(userId).map(UserPoint::getTotalPoints).orElse(0);
    }
}
