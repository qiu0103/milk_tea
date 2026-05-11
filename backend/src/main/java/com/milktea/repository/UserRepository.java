package com.milktea.repository;

import com.milktea.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findByUsernameIn(Collection<String> usernames);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
