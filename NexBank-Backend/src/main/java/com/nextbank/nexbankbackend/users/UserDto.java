package com.nextbank.nexbankbackend.users;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record UserDto(UUID id, String email, String username, String firstName,
                      String lastName, String phone, LocalDate dateOfBirth, String avatarUrl,
                      String role, String status, Instant emailVerifiedAt, boolean twoFactorEnabled, Instant createdAt) {


}
