package com.hyundai.way.domain.driver;

import com.hyundai.way.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "driver_account")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DriverAccount extends BaseEntity {

    @Id @GeneratedValue
    private Long id;

    @Column
    private String tokenHash;

    @Column
    private boolean isRevoked;

    @Column
    private String expiresAt;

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
