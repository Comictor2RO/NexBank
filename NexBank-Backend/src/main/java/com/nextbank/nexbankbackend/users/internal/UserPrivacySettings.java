package com.nextbank.nexbankbackend.users.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "user_privacy_settings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class UserPrivacySettings {
    @Id
    private UUID userId;

    private boolean searchableByUsername;

    UserPrivacySettings(UUID userId) {
        this.userId = userId;
        this.searchableByUsername = true;
    }

    void changeSearchable(boolean value){
        this.searchableByUsername = value;
    }
}
