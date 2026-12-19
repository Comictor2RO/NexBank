package com.nextbank.nexbankbackend.auth.internal;

import com.nextbank.nexbankbackend.accounts.AccountService;
import com.nextbank.nexbankbackend.shared.error.UnauthorizedException;
import com.nextbank.nexbankbackend.shared.security.JwtService;
import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class AuthService {
    private final UserService userService;
    private final AccountService accountService;
    private final JwtService jwtService;

    private TokenResponse issueTokens(UserDto user) {
        String id = user.id().toString();
        return new TokenResponse(jwtService.generateAccessToken(id, List.of(user.role())), jwtService.generateRefreshToken(id));
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        UserDto user = userService.createUser(request.email(), request.password(),request.username(), request.firstName(), request.lastName());
        accountService.createAccountFor(user.id());

        return user;
    }

    public TokenResponse login(LoginRequest request) {
        UserDto user = userService.authenticate(request.email(), request.password());
        return issueTokens(user);
    }

    public TokenResponse refreshToken(RefreshRequest request) {
        Claims claims = jwtService.parseRefreshToken(request.refreshToken()).orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        UserDto user = userService.findById(UUID.fromString(claims.getSubject())).orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if(!"ACTIVE".equals(user.status())){
            throw new UnauthorizedException("Invalid refresh token");
        }
        return issueTokens(user);
    }
}
