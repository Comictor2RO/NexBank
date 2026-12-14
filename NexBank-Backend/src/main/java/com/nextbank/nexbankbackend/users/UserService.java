package com.nextbank.nexbankbackend.users;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface UserService {
    UserDto createUser(String email, String rawPassword, String username, String firstName, String lastName);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    UserDto updateUser(UUID id, String username, String firstName, String lastName, String phone, LocalDate dateOfBirth);
    void deleteUser(UUID id, String rawPassword);
    Optional<UserDto> findById(UUID id);
    UserDto authenticate(String email, String rawPassword);
}
