package com.nextbank.nexbankbackend.auth.internal;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(
        @NotBlank String refreshToken
) { }
