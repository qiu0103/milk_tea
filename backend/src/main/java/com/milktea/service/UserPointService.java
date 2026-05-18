package com.milktea.service;

import com.milktea.domain.PointChangeType;
import com.milktea.domain.User;
import com.milktea.domain.UserPoint;
import com.milktea.domain.UserPointLog;
import com.milktea.repository.UserPointLogRepository;
import com.milktea.repository.UserPointRepository;
import com.milktea.repository.UserRepository;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class UserPointService {

    private final UserPointRepository userPointRepository;
    private final UserPointLogRepository userPointLogRepository;
    private final UserRepository userRepository;

    public UserPointService(
            UserPointRepository userPointRepository,
            UserPointLogRepository userPointLogRepository,
            UserRepository userRepository
    ) {
        this.userPointRepository = userPointRepository;
        this.userPointLogRepository = userPointLogRepository;
        this.userRepository = userRepository;
    }

    /**
     * 顾客注册成功后写入 0 余额汇总行。
     */
    @Transactional
    public void initializeForNewUser(Long userId) {
        if (userPointRepository.existsById(userId)) {
            return;
        }
        User ref = userRepository.getReferenceById(userId);
        UserPoint row = new UserPoint();
        row.setUser(ref);
        row.setTotalPoints(0);
        row.setUpdatedAt(Instant.now());
        userPointRepository.save(row);
    }

    /**
     * 读取当前可用积分；若无汇总行则从 legacy {@link User#points} 惰性回填一条。
     */
    @Transactional
    public int getTotalPointsOrMigrate(Long userId) {
        return userPointRepository.findById(userId).map(UserPoint::getTotalPoints).orElseGet(() -> {
            User u = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("用户不存在"));
            UserPoint row = new UserPoint();
            row.setUser(u);
            row.setTotalPoints(u.getPoints());
            row.setUpdatedAt(Instant.now());
            userPointRepository.save(row);
            return row.getTotalPoints();
        });
    }

    /**
     * 原子变更余额并写流水；{@code delta} 为负表示抵扣。
     */
    @Transactional
    public int adjustPointsAndLog(
            Long userId,
            int delta,
            PointChangeType changeType,
            String relatedNo,
            String remark
    ) {
        if (delta == 0) {
            return getTotalPointsOrMigrate(userId);
        }
        ensureRowExists(userId);
        Instant now = Instant.now();
        int updated = userPointRepository.adjustByDelta(userId, delta, now);
        if (updated != 1) {
            if (delta < 0) {
                throw ApiException.conflict("积分不足");
            }
            throw ApiException.pointsUpdateFailed("用户积分更新失败");
        }
        UserPoint fresh = userPointRepository.findById(userId).orElseThrow();
        UserPointLog log = new UserPointLog();
        log.setUser(userRepository.getReferenceById(userId));
        log.setChangeType(changeType);
        log.setDelta(delta);
        log.setRelatedNo(relatedNo);
        log.setBalanceAfter(fresh.getTotalPoints());
        log.setRemark(remark);
        log.setCreatedAt(now);
        userPointLogRepository.save(log);
        return fresh.getTotalPoints();
    }

    private void ensureRowExists(Long userId) {
        if (userPointRepository.existsById(userId)) {
            return;
        }
        getTotalPointsOrMigrate(userId);
    }
}
