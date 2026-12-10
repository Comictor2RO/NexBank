package com.nextbank.nexbankbackend.users.internal;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id
    private UUID id;

    private String email;

    private String passwordHash;

    private String username;

    private String firstName;

    private String lastName;

    private String phone;

    private LocalDate dateOfBirth;

    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private UserRole userRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private UserStatus userStatus;

    private Instant emailVerifiedAt;

    private boolean twoFactorEnabled;

    private int failedLoginAttempts;

    private Instant lockedUntil;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    public User(String email, String passwordHash, String username, String firstName, String lastName) {
        this.id = UUID.randomUUID();
        this.email = email.toLowerCase();
        this.passwordHash = passwordHash;
        this.username = username.toLowerCase();
        this.firstName = firstName;
        this.lastName = lastName;
        this.userRole = UserRole.USER;
        this.userStatus = UserStatus.ACTIVE;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void registerFailedLogin(){
        if(lockedUntil != null && !isLocked()){
            failedLoginAttempts = 0;
            lockedUntil = null;
        }
        failedLoginAttempts++;
        updatedAt = Instant.now();
        if(failedLoginAttempts >= 5){
            lockedUntil = Instant.now().plus(15, ChronoUnit.MINUTES);
        }
    }

    public void resetFailedLogins(){
        failedLoginAttempts = 0;
        updatedAt = Instant.now();
        lockedUntil = null;
    }

    public boolean isLocked(){
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }

}
