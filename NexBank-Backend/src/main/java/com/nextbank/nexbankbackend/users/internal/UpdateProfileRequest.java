package com.nextbank.nexbankbackend.users.internal;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

record UpdateProfileRequest(
        @Pattern(regexp = "^[a-zA-Z0-9_.]{3,30}$",
                message = "must be 3-30 characters: letters, digits, _ or .") String username,
        @Size(max = 100, message = "must be at most 100 characters") String firstName,
        @Size(max = 100, message = "must be at most 100 characters") String lastName,
        @Pattern(regexp = "^\\+[1-9]\\d{1,14}$",
                message = "must be in international format, e.g. +40712345678") String phone,
        @Past(message = "must be a date in the past") LocalDate dateOfBirth
) {}
