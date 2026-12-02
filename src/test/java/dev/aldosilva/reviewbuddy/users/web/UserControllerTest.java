package dev.aldosilva.reviewbuddy.users.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import dev.aldosilva.reviewbuddy.ApplicationProperties;
import dev.aldosilva.reviewbuddy.config.WebSecurityConfig;
import dev.aldosilva.reviewbuddy.users.domain.UserService;
import dev.aldosilva.reviewbuddy.users.domain.exceptions.EmailAlreadyRegisteredException;
import dev.aldosilva.reviewbuddy.users.domain.models.CreateUserCmd;
import dev.aldosilva.reviewbuddy.users.domain.models.Role;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(controllers = UserController.class)
@Import(WebSecurityConfig.class)
@EnableConfigurationProperties(ApplicationProperties.class)
class UserControllerTest {

    @Autowired
    private MockMvcTester mockMvc;

    @MockitoBean
    private UserService userService;

    private MockMvcTester.MockMvcRequestBuilder register(String name, String email, String password) {
        return mockMvc.post()
                .uri("/registration")
                .with(csrf())
                .param("name", name)
                .param("email", email)
                .param("password", password);
    }

    @Test
    void registrationPageIsPublicAndLinksToLogin() {
        var result = mockMvc.get().uri("/registration").exchange();

        assertThat(result).hasStatusOk().hasViewName("registration").bodyText().contains("href=\"/login\"");
    }

    @Test
    void validSubmissionCreatesUserAndRedirectsToLogin() {
        var result = register("Ana", "ana@example.com", "secret123").exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/login");
        var cmd = ArgumentCaptor.forClass(CreateUserCmd.class);
        verify(userService).createUser(cmd.capture());
        assertThat(cmd.getValue().email()).isEqualTo("ana@example.com");
        assertThat(cmd.getValue().role()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    void missingFieldsAreRejectedAndNoAccountIsCreated() {
        var result = register("", "", "").exchange();

        assertThat(result).hasStatusOk().hasViewName("registration");
        assertThat(result).model().extractingBindingResult("user").hasFieldErrors("name", "email", "password");
        verifyNoInteractions(userService);
    }

    @Test
    void invalidEmailIsRejectedAndNoAccountIsCreated() {
        var result = register("Ana", "not-an-email", "secret123").exchange();

        assertThat(result).hasStatusOk().hasViewName("registration");
        assertThat(result).model().extractingBindingResult("user").hasFieldErrors("email");
        verifyNoInteractions(userService);
    }

    @Test
    void duplicateEmailIsRejectedWithFieldError() {
        doThrow(new EmailAlreadyRegisteredException("ana@example.com"))
                .when(userService)
                .createUser(any());

        var result = register("Ana", "ana@example.com", "secret123").exchange();

        assertThat(result).hasStatusOk().hasViewName("registration");
        assertThat(result).model().extractingBindingResult("user").hasFieldErrors("email");
    }
}
