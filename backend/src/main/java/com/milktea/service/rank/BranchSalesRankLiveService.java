package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.ReportPeriod;
import com.milktea.service.BranchSalesReportService;
import com.milktea.web.dto.DailyBranchTopLiveResponse;
import com.milktea.web.dto.DailyBranchTopResponse;
import com.milktea.web.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class BranchSalesRankLiveService {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankLiveService.class);

    private final BranchSalesRankProperties properties;
    private final BranchSalesReportService branchSalesReportService;
    private final ObjectProvider<BranchSalesRankRedisReader> redisReader;

    /** 创建 BranchSalesRankLiveService 实例。 */
    public BranchSalesRankLiveService(
            BranchSalesRankProperties properties,
            BranchSalesReportService branchSalesReportService,
            ObjectProvider<BranchSalesRankRedisReader> redisReader
    ) {
        this.properties = properties;
        this.branchSalesReportService = branchSalesReportService;
        this.redisReader = redisReader;
    }



    //网点实时销量榜
    public DailyBranchTopLiveResponse getLiveTop(ReportPeriod period, int limit) {
        if (!properties.isEnabled()) {
            log.debug("Branch sales live rank: redis disabled, using MySQL fallback");
            /** 处理门店销量排行实时的 disabledResponse 逻辑。 */
            return disabledResponse(period, limit);
        }
        BranchSalesRankRedisReader reader = redisReader.getIfAvailable();
        if (reader == null) {
            log.warn("Branch sales live rank: redis enabled but reader bean missing, using MySQL fallback");
            /** 处理门店销量排行实时的 disabledResponse 逻辑。 */
            return disabledResponse(period, limit);
        }
        return reader.getLiveTop(period, limit);
    }

    /** 处理门店销量排行实时的 disabledResponse 逻辑。 */
    private DailyBranchTopLiveResponse disabledResponse(ReportPeriod period, int limit) {
        if (properties.isFallbackToMysqlOnRead()) {
            DailyBranchTopResponse mysql = branchSalesReportService.getBranchTop(period, null, limit);
            /** 处理门店销量排行实时的 DailyBranchTopLiveResponse 逻辑。 */
            return new DailyBranchTopLiveResponse(
                    mysql.period(),
                    mysql.date(),
                    mysql.periodStart(),
                    mysql.periodEnd(),
                    mysql.items(),
                    "MYSQL_FALLBACK"
            );
        }
        throw ApiException.serviceUnavailable("Redis 未启用");
    }
}
