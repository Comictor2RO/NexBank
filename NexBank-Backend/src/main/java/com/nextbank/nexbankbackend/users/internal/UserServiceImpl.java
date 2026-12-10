package com.nextbank.nexbankbackend.users.internal;

import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import com.nextbank.nexbankbackend.shared.error.ValidationException;
import com.nextbank.nexbankbackend.shared.error.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService  {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDto createUser(String email, String rawPassword, String username, String firstName, String lastName){
        if(email == null || rawPassword == null || username == null || firstName == null || lastName == null){
            throw new ValidationException("All fields are required");
        }

        if(email.isBlank() || rawPassword.isBlank() || username.isBlank() || firstName.isBlank() || lastName.isBlank()){
            throw new ValidationException("All fields are required");
        }

        String lowerEmail = email.toLowerCase().trim();
        String lowerUsername = username.toLowerCase().trim();

        if(userRepository.existsByEmail(lowerEmail)){
            throw new ConflictException("Email already exists");
        }

        if(userRepository.existsByUsername(lowerUsername)){
            throw new ConflictException("Username already exists");
        }

        String encodedPassword = passwordEncoder.encode(rawPassword);
        User user = new User(lowerEmail, encodedPassword, lowerUsername, firstName, lastName);
        try{
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e){
            throw new ConflictException("Email or Username already exists");
        }
        return userMapper.toDto(user);
    }
}
