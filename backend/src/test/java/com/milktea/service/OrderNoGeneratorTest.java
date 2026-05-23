package com.milktea.service;

import com.milktea.config.OrderProperties;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderNoGeneratorTest {

    private static final ZoneId ORDER_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_PART = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Pattern ORDER_NO_PATTERN = Pattern.compile("^O\\d{15}$");

    @Test
    void orderNoStartsWithTodayDate() {
        OrderNoGenerator generator = new OrderNoGenerator(new OrderProperties());
        String expectedDate = LocalDate.now(ORDER_ZONE).format(DATE_PART);

        for (int i = 0; i < 100; i++) {
            String orderNo = generator.next();
            assertTrue(ORDER_NO_PATTERN.matcher(orderNo).matches(), orderNo);
            assertTrue(orderNo.startsWith("O" + expectedDate), orderNo);
        }
    }

    @Test
    void orderNosAreUnique() {
        OrderNoGenerator generator = new OrderNoGenerator(new OrderProperties());
        Set<String> orderNos = new HashSet<>();
        for (int i = 0; i < 5_000; i++) {
            assertTrue(orderNos.add(generator.next()));
        }
        assertEquals(5_000, orderNos.size());
    }

    @Test
    void differentWorkersProduceDisjointSuffixRanges() {
        OrderProperties props0 = new OrderProperties();
        props0.getSnowflake().setWorkerId(0);
        OrderProperties props1 = new OrderProperties();
        props1.getSnowflake().setWorkerId(1);

        OrderNoGenerator gen0 = new OrderNoGenerator(props0);
        OrderNoGenerator gen1 = new OrderNoGenerator(props1);

        String no0 = gen0.next();
        String no1 = gen1.next();
        long suffix0 = Long.parseLong(no0.substring(9));
        long suffix1 = Long.parseLong(no1.substring(9));

        assertTrue(suffix0 < 312_500L, no0);
        assertTrue(suffix1 >= 312_500L && suffix1 < 625_000L, no1);
    }
}
