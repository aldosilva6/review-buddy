package dev.aldosilva.reviewbuddy.users.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.aldosilva.reviewbuddy.users.domain.exceptions.EmailAlreadyRegisteredException;
import dev.aldosilva.reviewbuddy.users.domain.models.CreateUserCmd;
import dev.aldosilva.reviewbuddy.users.domain.models.Role;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAccountWithEncodedPassword() {
        var service = new UserService(userRepository, passwordEncoder);
        when(userRepository.findByEmailIgnoreCase("ana@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");

        service.createUser(new CreateUserCmd("Ana", "ana@example.com", "secret123", Role.ROLE_USER));

        var saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ana@example.com");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
    }

    @Test
    void rejectsEmailAlreadyRegisteredAndSavesNothing() {
        var service = new UserService(userRepository, passwordEncoder);
        when(userRepository.findByEmailIgnoreCase("ANA@example.com")).thenReturn(Optional.of(new UserEntity()));

        assertThatThrownBy(() ->
                        service.createUser(new CreateUserCmd("Ana", "ANA@example.com", "secret123", Role.ROLE_USER)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void findsNamesByIdsInOneLookup() {
        var service = new UserService(userRepository, passwordEncoder);
        var ana = new UserEntity();
        ana.setId(1L);
        ana.setName("Ana Silva");
        var bob = new UserEntity();
        bob.setId(2L);
        bob.setName("Bob Lee");
        when(userRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(ana, bob));

        assertThat(service.findNamesByIds(Set.of(1L, 2L))).isEqualTo(Map.of(1L, "Ana Silva", 2L, "Bob Lee"));
    }
}
