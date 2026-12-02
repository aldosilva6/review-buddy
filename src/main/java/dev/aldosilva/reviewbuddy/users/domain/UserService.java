package dev.aldosilva.reviewbuddy.users.domain;

import dev.aldosilva.reviewbuddy.users.domain.exceptions.EmailAlreadyRegisteredException;
import dev.aldosilva.reviewbuddy.users.domain.exceptions.UserNotFoundException;
import dev.aldosilva.reviewbuddy.users.domain.models.CreateUserCmd;
import dev.aldosilva.reviewbuddy.users.domain.models.UpdateUserCmd;
import dev.aldosilva.reviewbuddy.users.domain.models.UserCredentialsDto;
import dev.aldosilva.reviewbuddy.users.domain.models.UserDto;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by aldo on Nov, 2026
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<UserCredentialsDto> findCredentialsByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email).map(this::toUserCredentialsDto);
    }

    @Transactional(readOnly = true)
    public Optional<UserDto> findById(Long id) {
        return userRepository.findById(id).map(this::toUserDto);
    }

    @Transactional(readOnly = true)
    public Map<Long, String> findNamesByIds(Collection<Long> ids) {
        return userRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(UserEntity::getId, UserEntity::getName));
    }

    @Transactional
    public void createUser(CreateUserCmd cmd) {
        if (userRepository.findByEmailIgnoreCase(cmd.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException(cmd.email());
        }
        var user = new UserEntity();
        user.setName(cmd.name());
        user.setEmail(cmd.email());
        user.setPassword(passwordEncoder.encode(cmd.password()));
        user.setRole(cmd.role());
        user.setCreatedAt(Instant.now());
        userRepository.save(user);
    }

    @Transactional
    public void updateUser(Long userId, UpdateUserCmd cmd) {
        var user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException("User not found"));
        userRepository.updateUser(user.getId(), cmd.name());
    }

    private UserDto toUserDto(UserEntity user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }

    private UserCredentialsDto toUserCredentialsDto(UserEntity user) {
        return new UserCredentialsDto(
                user.getId(), user.getName(), user.getEmail(), user.getPassword(), user.getRole());
    }
}
