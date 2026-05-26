package com.milktea.repository;

import com.milktea.domain.UserPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface UserPointRepository extends JpaRepository<UserPoint, Long> {

    /**
     * 原子增减积分：{@code delta} 为负时要求余额足够，否则影响行数为 0。
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE UserPoint u
            SET u.totalPoints = u.totalPoints + :delta,
                u.updatedAt = :now
            WHERE u.userId = :userId
              AND (:delta >= 0 OR u.totalPoints + :delta >= 0)
            """)
    /** 调整delta。 */
    int adjustByDelta(
            @Param("userId") Long userId,
            @Param("delta") int delta,
            @Param("now") Instant now
    );

    /**
     * 并发安全地创建积分汇总行：已存在则忽略（MySQL / H2 MySQL 模式）。
     */
    @Modifying
    @Query(
            value = """
                    /** 处理 user_point 逻辑。 */
                    INSERT INTO user_point (user_id, total_points, updated_at)
                    VALUES (:userId, :initialPoints, :now)
                    ON DUPLICATE KEY UPDATE user_id = user_id
                    """,
            nativeQuery = true
    )
    /** 处理 insertIfAbsent 逻辑。 */
    void insertIfAbsent(
            @Param("userId") Long userId,
            @Param("initialPoints") int initialPoints,
            @Param("now") Instant now
    );
}
