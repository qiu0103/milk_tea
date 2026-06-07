package com.milktea.repository;

import com.milktea.domain.PromoCampaign;
import com.milktea.domain.UserPromoClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserPromoClaimRepository extends JpaRepository<UserPromoClaim, Long> {

    boolean existsByUser_IdAndCampaign(long userId, PromoCampaign campaign);

    boolean existsByReturnEventKey(String returnEventKey);

    Optional<UserPromoClaim> findByReturnEventKey(String returnEventKey);

    Optional<UserPromoClaim> findByUser_IdAndCampaign(long userId, PromoCampaign campaign);
}
