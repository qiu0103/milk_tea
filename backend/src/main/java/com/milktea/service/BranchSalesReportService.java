package com.milktea.service;

import com.milktea.domain.ReportPeriod;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.web.dto.DailyBranchTopItemDto;
import com.milktea.web.dto.DailyBranchTopResponse;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class BranchSalesReportService {

    private final ShopOrderRepository shopOrderRepository;

    /** 创建 BranchSalesReportService 实例。 */
    public BranchSalesReportService(ShopOrderRepository shopOrderRepository) {
        this.shopOrderRepository = shopOrderRepository;
    }

    /** 获取门店top。 */
    public DailyBranchTopResponse getBranchTop(ReportPeriod period, LocalDate date, int limit) {
        ReportPeriod effectivePeriod = period != null ? period : ReportPeriod.DAY;
        LocalDate queryDate = date != null ? date : LocalDate.now(ReportPeriodBounds.SHANGHAI);
        ReportPeriodBounds.Bounds bounds = ReportPeriodBounds.resolve(effectivePeriod, queryDate);

        LocalDate today = LocalDate.now(ReportPeriodBounds.SHANGHAI);
        if (bounds.periodStart().isAfter(today)) {
            throw ApiException.unprocessable("不能查询未来周期");
        }
        if (limit < 1 || limit > 10) {
            throw ApiException.unprocessable("limit 须在 1 至 10 之间");
        }

        List<Object[]> rows = shopOrderRepository.findBranchSalesTopInRange(
                bounds.start(), bounds.end(), limit);
        List<DailyBranchTopItemDto> items = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            items.add(new DailyBranchTopItemDto(
                    i + 1,
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    ((Number) r[2]).longValue(),
                    toBigDecimal(r[3])
            ));
        }
        /** 处理门店销量报表的 DailyBranchTopResponse 逻辑。 */
        return new DailyBranchTopResponse(
                effectivePeriod,
                queryDate,
                bounds.periodStart(),
                bounds.periodEnd(),
                items
        );
    }

    /** 转换为bigdecimal。 */
    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        /** 处理门店销量报表的 BigDecimal 逻辑。 */
        return new BigDecimal(value.toString());
    }
}
