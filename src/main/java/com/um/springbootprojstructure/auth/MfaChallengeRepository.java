package com.um.springbootprojstructure.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface MfaChallengeRepository extends JpaRepository<MfaChallenge, Long> {

    Optional<MfaChallenge> findByChallengeIdAndVerifiedAtIsNullAndExpiresAtAfter(String challengeId, Instant now);
}

