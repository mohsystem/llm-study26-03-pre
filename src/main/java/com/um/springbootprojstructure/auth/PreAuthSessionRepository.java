package com.um.springbootprojstructure.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface PreAuthSessionRepository extends JpaRepository<PreAuthSession, Long> {

    Optional<PreAuthSession> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(String tokenHash, Instant now);
}

