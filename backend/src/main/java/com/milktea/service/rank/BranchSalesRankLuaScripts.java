package com.milktea.service.rank;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankLuaScripts {

    private final DefaultRedisScript<Long> applyDeltaScript;

    public BranchSalesRankLuaScripts() {
        applyDeltaScript = new DefaultRedisScript<>();
        applyDeltaScript.setLocation(new ClassPathResource("redis/rank_apply_delta.lua"));
        applyDeltaScript.setResultType(Long.class);
    }

    public Long applyDelta(
            StringRedisTemplate redis,
            String evtKey,
            long evtTtlSeconds,
            String branchKey,
            int countDelta,
            long centsDelta,
            String rankKeyDay,
            String amtKeyDay,
            String rankKeyWeek,
            String amtKeyWeek,
            String rankKeyMonth,
            String amtKeyMonth,
            long ttlDaySeconds,
            long ttlWeekSeconds,
            long ttlMonthSeconds
    ) {
        return redis.execute(
                applyDeltaScript,
                List.of(evtKey),
                Long.toString(evtTtlSeconds),
                branchKey,
                Integer.toString(countDelta),
                Long.toString(centsDelta),
                rankKeyDay,
                amtKeyDay,
                rankKeyWeek,
                amtKeyWeek,
                rankKeyMonth,
                amtKeyMonth,
                Long.toString(ttlDaySeconds),
                Long.toString(ttlWeekSeconds),
                Long.toString(ttlMonthSeconds)
        );
    }
}
