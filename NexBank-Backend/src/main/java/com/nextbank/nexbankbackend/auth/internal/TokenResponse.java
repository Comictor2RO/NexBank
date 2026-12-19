package com.nextbank.nexbankbackend.auth.internal;

public record TokenResponse(
        String accessToken,
        String refreshToken
) { }
