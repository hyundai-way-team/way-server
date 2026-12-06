package com.hyundai.way.domain.driver;

import com.hyundai.way.domain.pickup.domain.Pickup;
import com.hyundai.way.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Getter
@Table(name = "driver_account")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DriverAccount extends BaseEntity {

    @Id @GeneratedValue
    @Column(name = "driver_account_id")
    private Long id;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "is_revoked",nullable = false)
    private boolean isRevoked;

    @Column(name = "expires_at", nullable = false)
    private String expiresAt;

    @OneToMany(mappedBy = "driverAccount")
    private List<Pickup> pickups;

    //=== Constructor ===

    @Builder(access = AccessLevel.PRIVATE)
    private DriverAccount(String tokenHash, boolean isRevoked, String expiresAt) {
        this.tokenHash = tokenHash;
        this.isRevoked = isRevoked;
        this.expiresAt = expiresAt;
    }

    public static DriverAccount create(String tokenHash, boolean isRevoked, String expiresAt) {
        return DriverAccount.builder()
                .tokenHash(tokenHash)
                .isRevoked(isRevoked)
                .expiresAt(expiresAt)
                .build();
    }
}
