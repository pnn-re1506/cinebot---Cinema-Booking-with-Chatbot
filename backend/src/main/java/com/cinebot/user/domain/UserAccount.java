package com.cinebot.user.domain;

import com.cinebot.common.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Member account row ({@code users}). */
@Entity
@Table(name = "users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone")
    private String phone;

    @Convert(converter = RoleConverter.class)
    @Column(name = "role", nullable = false)
    private Role role;

    @Column(name = "preferred_locale", nullable = false)
    private String preferredLocale;

    @Column(name = "vip_since")
    private Instant vipSince;

    @Column(name = "vip_until")
    private Instant vipUntil;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserAccount() {
    }

    public UserAccount(
            String email,
            String passwordHash,
            String fullName,
            String phone,
            Role role,
            String preferredLocale,
            Instant vipSince,
            Instant vipUntil,
            boolean seed,
            Instant createdAt) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.preferredLocale = preferredLocale;
        this.vipSince = vipSince;
        this.vipUntil = vipUntil;
        this.seed = seed;
        this.createdAt = createdAt;
    }

    public void updateProfile(String fullName, String phone, String preferredLocale) {
        this.fullName = fullName;
        this.phone = phone;
        this.preferredLocale = preferredLocale;
    }

    public void applySeed(
            String passwordHash,
            String fullName,
            String phone,
            Role role,
            String preferredLocale,
            Instant vipSince,
            Instant vipUntil) {
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.preferredLocale = preferredLocale;
        this.vipSince = vipSince;
        this.vipUntil = vipUntil;
        this.seed = true;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public Role getRole() {
        return role;
    }

    public String getPreferredLocale() {
        return preferredLocale;
    }

    public Instant getVipSince() {
        return vipSince;
    }

    public Instant getVipUntil() {
        return vipUntil;
    }

    public boolean isSeed() {
        return seed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
