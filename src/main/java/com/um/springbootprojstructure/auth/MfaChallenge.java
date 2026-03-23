package com.um.springbootprojstructure.auth;

import com.um.springbootprojstructure.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "mfa_challenges",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_mfa_challenges_challenge_id", columnNames = {"challenge_id"})
        }
)
public class MfaChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challenge_id", nullable = false, updatable = false, length = 36)
    private String challengeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "preauth_token_hash", nullable = false, length = 64, updatable = false)
    private String preAuthTokenHash;

    @Column(name = "otp_hash", nullable = false, length = 64, updatable = false)
    private String otpHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    protected MfaChallenge() {
        // for JPA
    }

    public MfaChallenge(User user, String preAuthTokenHash, String otpHash, Instant expiresAt) {
        this.user = user;
        this.preAuthTokenHash = preAuthTokenHash;
        this.otpHash = otpHash;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
        if (this.challengeId == null) {
            this.challengeId = UUID.randomUUID().toString();
        }
    }

    public Long getId() {
        return id;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public User getUser() {
        return user;
    }

    public String getPreAuthTokenHash() {
        return preAuthTokenHash;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void markVerified() {
        this.verifiedAt = Instant.now();
    }

    public boolean isActive(Instant now) {
        return verifiedAt == null && expiresAt.isAfter(now);
    }
}

