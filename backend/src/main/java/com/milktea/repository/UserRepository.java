package com.milktea.repository;

import com.milktea.domain.Role;
import com.milktea.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findByUsernameIn(Collection<String> usernames);

    Optional<User> findByUsername(String username);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.branch WHERE u.username = :username")
    Optional<User> findFetchedForLogin(@Param("username") String username);

    boolean existsByUsername(String username);

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.branch WHERE u.phone = :phone")
    Optional<User> findFetchedForLoginByPhone(@Param("phone") String phone);

    Optional<User> findFirstByRoleAndBranch_Id(Role role, Long branchId);
}
