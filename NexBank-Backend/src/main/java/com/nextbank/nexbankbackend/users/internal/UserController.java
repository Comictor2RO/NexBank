package com.nextbank.nexbankbackend.users.internal;

import com.nextbank.nexbankbackend.shared.error.NotFoundException;
import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;


@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
class UserController {
    private final UserService userService;

    private UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }

    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public UserDto me(Authentication authentication) {
        UUID id = currentUserId(authentication);
        return userService.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @PatchMapping("/me")
    public UserDto updateMe(Authentication authentication, @Valid @RequestBody UpdateProfileRequest request){
        UUID id = currentUserId(authentication);
        return userService.updateUser(id, request.username(), request.firstName(), request.lastName(), request.phone(), request.dateOfBirth());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMe(Authentication authentication, @Valid @RequestBody DeleteProfileRequest request) {
        UUID id = currentUserId(authentication);
        userService.deleteUser(id, request.password());
    }
}
