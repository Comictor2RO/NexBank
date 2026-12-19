package com.nextbank.nexbankbackend.users.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface UserPrivacySettingsRepository extends JpaRepository<UserPrivacySettings, UUID> { }
