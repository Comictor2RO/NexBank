package com.nextbank.nexbankbackend.auth.internal;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "email is required") @Email(message = "must be a valid email address") @Size(max = 255) String email,
    @NotBlank(message = "password is required") @Size(min = 10, max = 72, message = "must be 10-72 characters") String password,

    @NotBlank(message = "username is required") @Pattern(regexp = "^[a-zA-Z0-9_.]{3,30}$", message = "must be 3-30 characters: letters, digits, _ or .") String username,
    @NotBlank(message = "first name is required") @Size(max = 100, message = "must be at most 100 characters") String firstName,
    @NotBlank(message = "last name is required") @Size(max = 100, message = "must be at most 100 characters") String lastName
    ) { }
