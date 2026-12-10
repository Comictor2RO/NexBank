package com.nextbank.nexbankbackend.users;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    UserDto createUser(String email, String rawPassword, String username, String firstName, String lastName);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    Optional<UserDto> findById(UUID id);
    UserDto authenticate(String email, String rawPassword);
}
