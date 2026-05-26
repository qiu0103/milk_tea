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

    /** 查找usernamein。 */
    List<User> findByUsernameIn(Collection<String> usernames);

    /** 查找username。 */
    Optional<User> findByUsername(String username);

    /** 查找fetched登录。 */
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.branch WHERE u.username = :username")
    Optional<User> findFetchedForLogin(@Param("username") String username);

    /** 处理 existsByUsername 逻辑。 */
    boolean existsByUsername(String username);

    /** 查找first角色门店ID。 */
    Optional<User> findFirstByRoleAndBranch_Id(Role role, Long branchId);
}
