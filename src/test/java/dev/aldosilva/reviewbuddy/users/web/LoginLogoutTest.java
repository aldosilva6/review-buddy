package dev.aldosilva.reviewbuddy.users.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import dev.aldosilva.reviewbuddy.ApplicationProperties;
import dev.aldosilva.reviewbuddy.config.WebSecurityConfig;
import dev.aldosilva.reviewbuddy.users.domain.UserService;
import dev.aldosilva.reviewbuddy.users.domain.models.Role;
import dev.aldosilva.reviewbuddy.users.domain.models.UserCredentialsDto;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(controllers = UserController.class)
@Import({WebSecurityConfig.class, LoginLogoutTest.AuthBeans.class})
@EnableConfigurationProperties(ApplicationProperties.class)
class LoginLogoutTest {

    /** Mirrors the production authentication wiring, backed by the mocked UserService. */
    @TestConfiguration
    static class AuthBeans {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }

        @Bean
        UserDetailsService userDetailsService(UserService userService) {
            return email -> userService
                    .findCredentialsByEmail(email)
                    .map(c -> (org.springframework.security.core.userdetails.UserDetails) new User(
                            c.email(),
                            c.password(),
                            List.of(new SimpleGrantedAuthority(c.role().name()))))
                    .orElseThrow(() -> new UsernameNotFoundException(email));
        }

        @Bean
        AuthenticationManager authenticationManager(UserDetailsService uds, PasswordEncoder pe) {
            var provider = new DaoAuthenticationProvider(uds);
            provider.setPasswordEncoder(pe);
            return new ProviderManager(provider);
        }
    }

    /** Principal exposing getName(), as the layout's user menu expects of the real SecurityUser. */
    static class NamedUser extends User {
        NamedUser() {
            super("ana@example.com", "x", List.of(new SimpleGrantedAuthority("ROLE_USER")));
        }

        public String getName() {
            return "Ana";
        }
    }

    @Autowired
    private MockMvcTester mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserService userService;

    @BeforeEach
    void setUp() {
        when(userService.findCredentialsByEmail("ana@example.com"))
                .thenReturn(Optional.of(new UserCredentialsDto(
                        10L, "Ana", "ana@example.com", passwordEncoder.encode("secret123"), Role.ROLE_USER)));
        when(userService.findCredentialsByEmail("nobody@example.com")).thenReturn(Optional.empty());
    }

    @Test
    void loginPageHasRequiredFieldsAndLinksToRegistration() {
        var result = mockMvc.get().uri("/login").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("name=\"username\"")
                .contains("name=\"password\"")
                .contains("required")
                .contains("New here?")
                .contains("href=\"/registration\"");
    }

    @Test
    void validCredentialsStartSessionAndRedirectToProducts() {
        var result = mockMvc.post()
                .uri("/login")
                .with(csrf())
                .param("username", "ana@example.com")
                .param("password", "secret123")
                .exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/products");
        assertThat(result.getRequest().getSession(false)).isNotNull();
    }

    @Test
    void wrongPasswordIsRejectedWithErrorMessage() {
        var result = mockMvc.post()
                .uri("/login")
                .with(csrf())
                .param("username", "ana@example.com")
                .param("password", "wrong")
                .exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/login?error");
        assertThat(mockMvc.get().uri("/login?error").exchange()).bodyText().contains("Invalid email or password.");
    }

    @Test
    void unknownEmailIsRejected() {
        var result = mockMvc.post()
                .uri("/login")
                .with(csrf())
                .param("username", "nobody@example.com")
                .param("password", "secret123")
                .exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/login?error");
    }

    @Test
    void logoutReturnsToHomePage() {
        var logout = mockMvc.post()
                .uri("/logout")
                .with(user(new NamedUser()))
                .with(csrf())
                .exchange();

        assertThat(logout).hasStatus3xxRedirection().hasRedirectedUrl("/");
    }

    @Test
    void anonymousPagesShowLoginLinkAndNoLogout() {
        var result = mockMvc.get().uri("/login").exchange();

        assertThat(result).bodyText().contains("Log in").doesNotContain("Log out");
    }

    @Test
    void authenticatedPagesShowUserMenuWithLogout() {
        var result = mockMvc.get().uri("/login").with(user(new NamedUser())).exchange();

        assertThat(result).hasStatusOk().bodyText().contains("id=\"user-menu\"").contains("Log out");
    }
}
