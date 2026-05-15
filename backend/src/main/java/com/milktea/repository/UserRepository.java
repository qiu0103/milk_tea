package com.milktea.repository;

import com.milktea.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findByUsernameIn(Collection<String> usernames);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    /** 原子增减积分，避免并发丢失更新；delta 可为负（退单扣回）。 */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.points = u.points + :delta WHERE u.id = :userId")
    int incrementPointsById(@Param("userId") Long userId, @Param("delta") int delta);
}
