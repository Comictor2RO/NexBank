package com.nextbank.nexbankbackend.users.internal;

import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import com.nextbank.nexbankbackend.shared.error.ValidationException;
import com.nextbank.nexbankbackend.shared.error.ConflictException;
import com.nextbank.nexbankbackend.shared.error.UnauthorizedException;
import com.nextbank.nexbankbackend.shared.error.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class UserServiceImpl implements UserService  {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserPrivacySettingsRepository userPrivacySettingsRepository;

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


        userPrivacySettingsRepository.save(new UserPrivacySettings(user.getId()));
        return userMapper.toDto(user);
    }

    @Override
    public boolean existsByEmail(String email){
        if(email == null || email.isBlank()){
            return false;
        }

        String lowerEmail = email.toLowerCase().trim();
        return userRepository.existsByEmail(lowerEmail);
    }

    @Override
    public boolean existsByUsername(String username){
        if(username == null || username.isBlank()){
            return false;
        }

        String lowerUsername = username.toLowerCase().trim();
        return userRepository.existsByUsername(lowerUsername);
    }

    @Override
    public UserDto updateUser(UUID id, String username, String firstName, String lastName, String phone, LocalDate dateOfBirth) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        if(user.getUserStatus() != UserStatus.ACTIVE)
            throw new UnauthorizedException("Invalid credentials");

        if(username != null){
            username = username.toLowerCase().trim();
            if(!username.isBlank())
            {
                if(!username.equals(user.getUsername()))
                    if(userRepository.existsByUsername(username))
                        throw new ConflictException("Username already exists");
            }
            else
                throw new ValidationException("Username cannot be empty");
        }

        try{
            user.updateProfile(username, firstName, lastName, phone, dateOfBirth);
            userRepository.saveAndFlush(user);
        }
        catch(DataIntegrityViolationException e){
            throw new ConflictException("Error updating user");
        }
        return userMapper.toDto(user);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public void deleteUser(UUID id, String rawPassword) {
        if(rawPassword == null || rawPassword.isBlank())
            throw new UnauthorizedException("Invalid credentials");

        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        if(user.getUserStatus() != UserStatus.ACTIVE)
            throw new UnauthorizedException("Invalid credentials");

        if (user.isLocked()) {
            throw new UnauthorizedException("Invalid credentials");
        }

        if(!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            user.registerFailedLogin();
            userRepository.saveAndFlush(user);
            throw new UnauthorizedException("Invalid credentials");
        }

        user.markDeleted();
        userRepository.saveAndFlush(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDto> findById(UUID id){
        return userRepository.findById(id).map(userMapper::toDto);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public UserDto authenticate(String email, String rawPassword){
        if(email == null || email.isBlank() || rawPassword == null || rawPassword.isBlank()){
            throw new UnauthorizedException("Invalid credentials");
        }

        Optional<User> user = userRepository.findByEmail(email.toLowerCase().trim());
        if(user.isEmpty()){
            throw new UnauthorizedException("Invalid credentials");
        }

        User userEntity = user.get();
        if(userEntity.isLocked()){
            throw new UnauthorizedException("Invalid credentials");
        }

        if(!passwordEncoder.matches(rawPassword, userEntity.getPasswordHash())){
            userEntity.registerFailedLogin();
            userRepository.saveAndFlush(userEntity);
            throw new UnauthorizedException("Invalid credentials");
        }

        if(userEntity.getUserStatus() != UserStatus.ACTIVE){
            throw new UnauthorizedException("Invalid credentials");
        }

        userEntity.resetFailedLogins();
        userRepository.saveAndFlush(userEntity);
        return userMapper.toDto(userEntity);
    }
}
