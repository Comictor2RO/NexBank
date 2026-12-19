package com.nextbank.nexbankbackend.users;

import java.util.UUID;

public record PublicUserDto(UUID id, String username, String avatarUrl) {}
