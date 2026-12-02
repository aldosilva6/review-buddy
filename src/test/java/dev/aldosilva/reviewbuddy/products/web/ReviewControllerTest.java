package dev.aldosilva.reviewbuddy.products.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import dev.aldosilva.reviewbuddy.ApplicationProperties;
import dev.aldosilva.reviewbuddy.NamedTestUser;
import dev.aldosilva.reviewbuddy.config.WebSecurityConfig;
import dev.aldosilva.reviewbuddy.products.domain.ProductService;
import dev.aldosilva.reviewbuddy.products.domain.ReviewService;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CategoryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import dev.aldosilva.reviewbuddy.users.UsersAPI;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(controllers = ReviewController.class)
@Import(WebSecurityConfig.class)
@EnableConfigurationProperties(ApplicationProperties.class)
class ReviewControllerTest {

    @Autowired
    private MockMvcTester mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private UsersAPI usersAPI;

    @BeforeEach
    void setUp() {
        var product = new ProductDto(
                7L,
                2L,
                "TaskFlow",
                "Minimalist task manager",
                "Desc",
                new CategoryDto(1L, "Productivity", "productivity"),
                "https://taskflow.example.com",
                null,
                Instant.now(),
                null,
                0L);
        when(productService.findById(7L)).thenReturn(Optional.of(product));
        when(usersAPI.getCurrentUserId()).thenReturn(Optional.of(10L));
    }

    private MockMvcTester.MockMvcRequestBuilder submit(String rating, String liked, String improved) {
        var request = mockMvc.post()
                .uri("/products/7/review")
                .with(user(new NamedTestUser()))
                .with(csrf());
        if (rating != null) {
            request = request.param("rating", rating);
        }
        return request.param("liked", liked).param("improved", improved);
    }

    @Test
    void formNamesTheProductAndCollectsRatingAndBothTexts() {
        var result = mockMvc.get()
                .uri("/products/7/review")
                .with(user(new NamedTestUser()))
                .exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/review-form")
                .bodyText()
                .contains("You're reviewing")
                .contains("TaskFlow")
                .contains("name=\"rating\"")
                .contains("value=\"1\"")
                .contains("value=\"5\"")
                .contains("name=\"liked\"")
                .contains("name=\"improved\"")
                .contains("href=\"/products/7\"");
    }

    @Test
    void noRatingIsPreselected() {
        var result = mockMvc.get()
                .uri("/products/7/review")
                .with(user(new NamedTestUser()))
                .exchange();

        assertThat(result).bodyText().doesNotContain("checked=\"checked\"");
    }

    @Test
    void formForUnknownProductIsNotFound() {
        when(productService.findById(999L)).thenReturn(Optional.empty());

        var result = mockMvc.get()
                .uri("/products/999/review")
                .with(user(new NamedTestUser()))
                .exchange();

        assertThat(result).hasStatus(404).hasViewName("error/404");
    }

    @Test
    void anonymousUserIsSentToLoginAndNothingIsSaved() {
        var form = mockMvc.get().uri("/products/7/review").exchange();
        var post = mockMvc.post()
                .uri("/products/7/review")
                .with(csrf())
                .param("rating", "5")
                .param("liked", "a")
                .param("improved", "b")
                .exchange();

        assertThat(form).hasStatus3xxRedirection();
        assertThat(form.getResponse().getRedirectedUrl()).endsWith("/login");
        assertThat(post).hasStatus3xxRedirection();
        assertThat(post.getResponse().getRedirectedUrl()).endsWith("/login");
        verify(reviewService, never()).createReview(any());
    }

    @Test
    void validSubmissionSavesReviewForCurrentUserAndRedirectsToProductPage() {
        var result = submit("4", "Great onboarding", "Needs dark mode").exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/products/7");
        var cmd = ArgumentCaptor.forClass(CreateReviewCmd.class);
        verify(reviewService).createReview(cmd.capture());
        assertThat(cmd.getValue()).isEqualTo(new CreateReviewCmd(7L, 10L, 4, "Great onboarding", "Needs dark mode"));
    }

    @Test
    void missingRatingIsRejectedAndNothingIsSaved() {
        var result = submit(null, "Great", "Needs work").exchange();

        assertThat(result).hasStatusOk().hasViewName("products/review-form");
        assertThat(result).model().extractingBindingResult("review").hasFieldErrors("rating");
        verify(reviewService, never()).createReview(any());
    }

    @Test
    void blankTextsAreRejectedAndNothingIsSaved() {
        var result = submit("3", "   ", "").exchange();

        assertThat(result).hasStatusOk().hasViewName("products/review-form");
        assertThat(result).model().extractingBindingResult("review").hasFieldErrors("liked", "improved");
        verify(reviewService, never()).createReview(any());
    }

    @Test
    void ratingOutsideOneToFiveIsRejected() {
        for (var invalid : new String[] {"0", "6", "-1"}) {
            var result = submit(invalid, "Great", "Needs work").exchange();

            assertThat(result).hasStatusOk().hasViewName("products/review-form");
            assertThat(result).model().extractingBindingResult("review").hasFieldErrors("rating");
        }
        verify(reviewService, never()).createReview(any());
    }

    @Test
    void ratingBoundariesOneAndFiveAreAccepted() {
        assertThat(submit("1", "a", "b").exchange()).hasStatus3xxRedirection();
        assertThat(submit("5", "a", "b").exchange()).hasStatus3xxRedirection();
    }

    @Test
    void makerReviewingOwnProductIsRejectedWithMessage() {
        doThrow(new CannotReviewOwnProductException()).when(reviewService).createReview(any());

        var result = submit("5", "Great", "Nothing").exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/review-form")
                .bodyText()
                .contains("review your own product.");
    }

    @Test
    void secondReviewOfSameProductIsRejectedWithMessage() {
        doThrow(new AlreadyReviewedException()).when(reviewService).createReview(any());

        var result = submit("5", "Great", "Nothing").exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/review-form")
                .bodyText()
                .contains("You have already reviewed this product.");
    }
}
