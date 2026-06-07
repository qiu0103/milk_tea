package com.milktea.repository;

import com.milktea.domain.UserPromoPopupLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface UserPromoPopupLogRepository extends JpaRepository<UserPromoPopupLog, Long> {

    boolean existsByUser_IdAndPopupDate(long userId, LocalDate popupDate);

    Optional<UserPromoPopupLog> findByUser_IdAndPopupDate(long userId, LocalDate popupDate);
}
