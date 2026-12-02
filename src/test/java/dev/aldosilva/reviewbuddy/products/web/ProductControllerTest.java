package dev.aldosilva.reviewbuddy.products.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import dev.aldosilva.reviewbuddy.ApplicationProperties;
import dev.aldosilva.reviewbuddy.config.WebSecurityConfig;
import dev.aldosilva.reviewbuddy.products.domain.ProductService;
import dev.aldosilva.reviewbuddy.products.domain.ProductSummaryService;
import dev.aldosilva.reviewbuddy.products.domain.ReviewService;
import dev.aldosilva.reviewbuddy.products.domain.models.CategoryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateProductCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductSummaryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.RatingSummaryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.ReviewDto;
import dev.aldosilva.reviewbuddy.products.domain.models.StarShareDto;
import dev.aldosilva.reviewbuddy.shared.BadRequestException;
import dev.aldosilva.reviewbuddy.shared.PagedResult;
import dev.aldosilva.reviewbuddy.users.UsersAPI;
import java.time.Instant;
import java.util.List;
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

/**
 * Created by aldo on Nov, 2026
 */
@WebMvcTest(controllers = ProductController.class)
@Import(WebSecurityConfig.class)
@EnableConfigurationProperties(ApplicationProperties.class)
class ProductControllerTest {

    /** Principal exposing getName(), as the layout's user menu expects of the real SecurityUser. */
    static class NamedUser extends org.springframework.security.core.userdetails.User {
        NamedUser() {
            super(
                    "ana@example.com",
                    "x",
                    List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")));
        }

        public String getName() {
            return "Ana";
        }
    }

    @Autowired
    private MockMvcTester mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private UsersAPI usersAPI;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private ProductSummaryService summaryService;

    private static final List<CategoryDto> CATEGORIES =
            List.of(new CategoryDto(1L, "Design", "design"), new CategoryDto(2L, "Productivity", "productivity"));

    @BeforeEach
    void setUp() {
        when(productService.listCategories()).thenReturn(CATEGORIES);
    }

    @Test
    void rendersProductListOnDefaultPage() {
        var product = new ProductDto(
                1L,
                2L,
                "TaskFlow",
                "Minimalist task manager for small teams",
                "A focused task manager.",
                new CategoryDto(2L, "Productivity", "productivity"),
                "https://taskflow.example.com",
                "https://images.unsplash.com/photo-1",
                Instant.parse("2026-01-01T00:00:00Z"),
                null,
                0L);
        var paged = new PagedResult<>(List.of(product), 1, 2, 12, true, false);
        when(productService.listProducts(1, 6, null, null, "newest")).thenReturn(paged);

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/list")
                .model()
                .containsEntry("products", paged)
                .containsEntry("categories", CATEGORIES)
                .containsEntry("q", null)
                .containsEntry("category", null)
                .containsEntry("sort", "newest");
    }

    @Test
    void passesPageParamThroughToService() {
        var paged = new PagedResult<ProductDto>(List.of(), 2, 2, 12, false, true);
        when(productService.listProducts(2, 6, null, null, "newest")).thenReturn(paged);

        var result = mockMvc.get().uri("/products").param("page", "2").exchange();

        assertThat(result).hasStatusOk().hasViewName("products/list").model().containsEntry("products", paged);
    }

    @Test
    void passesSearchQueryCategorySlugAndSortThroughToService() {
        var paged = new PagedResult<ProductDto>(List.of(), 1, 1, 0, false, false);
        when(productService.listProducts(1, 6, "flow", "productivity", "name_asc"))
                .thenReturn(paged);

        var result = mockMvc.get()
                .uri("/products")
                .param("q", "flow")
                .param("category", "productivity")
                .param("sort", "name_asc")
                .exchange();

        assertThat(result)
                .hasStatusOk()
                .model()
                .containsEntry("q", "flow")
                .containsEntry("category", "productivity")
                .containsEntry("sort", "name_asc");
    }

    @Test
    void treatsBlankSearchAndCategoryAsAbsent() {
        var paged = new PagedResult<ProductDto>(List.of(), 1, 1, 0, false, false);
        when(productService.listProducts(1, 6, null, null, "newest")).thenReturn(paged);

        var result = mockMvc.get()
                .uri("/products")
                .param("q", "   ")
                .param("category", "")
                .exchange();

        assertThat(result).hasStatusOk().model().containsEntry("q", null).containsEntry("category", null);
    }

    @Test
    void isPubliclyAccessibleWithoutAuthentication() {
        when(productService.listProducts(1, 6, null, null, "newest"))
                .thenReturn(new PagedResult<>(List.of(), 1, 1, 0, false, false));

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result).hasStatusOk();
    }

    private MockMvcTester.MockMvcRequestBuilder submit(String name, String tagline, String url, String category) {
        return mockMvc.post()
                .uri("/products/submit")
                .with(user(new NamedUser()))
                .with(csrf())
                .param("name", name)
                .param("tagline", tagline)
                .param("url", url)
                .param("category", category)
                .param("description", "A focused task manager.")
                .param("cover", "");
    }

    @Test
    void submitFormShowsFieldsPublicNoticeAndCategories() {
        var result = mockMvc.get()
                .uri("/products/submit")
                .with(user(new NamedUser()))
                .exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/submit")
                .bodyText()
                .contains("name=\"tagline\"")
                .contains("maxlength=\"100\"")
                .contains("value=\"design\"")
                .contains("Products are public once submitted");
    }

    @Test
    void anonymousUserCannotSubmitAndIsSentToLogin() {
        var form = mockMvc.get().uri("/products/submit").exchange();
        var post = mockMvc.post()
                .uri("/products/submit")
                .with(csrf())
                .param("name", "X")
                .exchange();

        assertThat(form).hasStatus3xxRedirection();
        assertThat(form.getResponse().getRedirectedUrl()).endsWith("/login");
        assertThat(post).hasStatus3xxRedirection();
        verifyNoInteractions(usersAPI);
    }

    @Test
    void validSubmissionCreatesProductForCurrentUserAndRedirects() {
        when(usersAPI.getCurrentUserId()).thenReturn(Optional.of(10L));

        var result = submit("TaskFlow", "Minimalist task manager", "https://taskflow.example.com", "productivity")
                .exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/products");
        var cmd = ArgumentCaptor.forClass(CreateProductCmd.class);
        verify(productService).createProduct(cmd.capture());
        assertThat(cmd.getValue().makerId()).isEqualTo(10L);
        assertThat(cmd.getValue().categorySlug()).isEqualTo("productivity");
        assertThat(cmd.getValue().websiteUrl()).isEqualTo("https://taskflow.example.com");
    }

    @Test
    void missingRequiredFieldsAreRejectedAndNothingIsCreated() {
        var result = submit("", "", "", "").exchange();

        assertThat(result).hasStatusOk().hasViewName("products/submit");
        assertThat(result)
                .model()
                .extractingBindingResult("product")
                .hasFieldErrors("name", "tagline", "url", "category");
        verify(productService, org.mockito.Mockito.never()).createProduct(any());
    }

    @Test
    void taglineOver100CharactersIsRejected() {
        var result = submit("TaskFlow", "x".repeat(101), "https://taskflow.example.com", "design")
                .exchange();

        assertThat(result).hasStatusOk().hasViewName("products/submit");
        assertThat(result).model().extractingBindingResult("product").hasFieldErrors("tagline");
        verify(productService, org.mockito.Mockito.never()).createProduct(any());
    }

    @Test
    void taglineOfExactly100CharactersIsAccepted() {
        when(usersAPI.getCurrentUserId()).thenReturn(Optional.of(10L));

        var result = submit("TaskFlow", "x".repeat(100), "https://taskflow.example.com", "design")
                .exchange();

        assertThat(result).hasStatus3xxRedirection();
    }

    @Test
    void invalidUrlIsRejected() {
        var result = submit("TaskFlow", "Tagline", "not a url", "design").exchange();

        assertThat(result).hasStatusOk().hasViewName("products/submit");
        assertThat(result).model().extractingBindingResult("product").hasFieldErrors("url");
        verify(productService, org.mockito.Mockito.never()).createProduct(any());
    }

    @Test
    void invalidCoverUrlIsRejectedButBlankCoverIsAllowed() {
        var result = submit("TaskFlow", "Tagline", "https://taskflow.example.com", "design")
                .param("cover", "nope")
                .exchange();

        assertThat(result).hasStatusOk().hasViewName("products/submit");
        assertThat(result).model().extractingBindingResult("product").hasFieldErrors("cover");
    }

    @Test
    void unknownCategoryIsRejected() {
        when(usersAPI.getCurrentUserId()).thenReturn(Optional.of(10L));
        doThrow(new BadRequestException("Unknown category"))
                .when(productService)
                .createProduct(any());

        var result = submit("TaskFlow", "Tagline", "https://taskflow.example.com", "bogus")
                .exchange();

        assertThat(result).hasStatusOk().hasViewName("products/submit");
        assertThat(result).model().extractingBindingResult("product").hasFieldErrors("category");
    }

    private static ProductDto card(Long id, Double averageRating, long reviewCount, String coverImageUrl) {
        return new ProductDto(
                id,
                2L,
                "TaskFlow",
                "Minimalist task manager",
                "A focused task manager.",
                new CategoryDto(2L, "Productivity", "productivity"),
                "https://taskflow.example.com",
                coverImageUrl,
                Instant.parse("2026-01-01T00:00:00Z"),
                averageRating,
                reviewCount);
    }

    private void stubList(ProductDto... products) {
        when(productService.listProducts(1, 6, null, null, "newest"))
                .thenReturn(new PagedResult<>(List.of(products), 1, 1, products.length, false, false));
    }

    @Test
    void anonymousVisitorSeesCardWithNameTaglineCategoryAndProductLink() {
        stubList(card(7L, 4.5, 12, "https://img.example.com/c.png"));

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("TaskFlow")
                .contains("Minimalist task manager")
                .contains("Productivity")
                .contains("href=\"/products/7\"");
    }

    @Test
    void cardShowsAverageRatingAndReviewCount() {
        stubList(card(7L, 4.5, 12, null));

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result).bodyText().contains("4.5").contains("(12 reviews)");
    }

    @Test
    void productWithoutReviewsIsListedWithZeroReviewsAndNoRating() {
        stubList(card(7L, null, 0, null));

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("TaskFlow")
                .contains("(0 reviews)")
                .doesNotContain("fa-star");
    }

    @Test
    void singleReviewIsNotPluralized() {
        stubList(card(7L, 5.0, 1, null));

        assertThat(mockMvc.get().uri("/products").exchange()).bodyText().contains("(1 review)");
    }

    @Test
    void emptyListShowsEmptyStateInsteadOfError() {
        when(productService.listProducts(1, 6, null, null, "newest"))
                .thenReturn(new PagedResult<ProductDto>(List.of(), 1, 1, 0, false, false));

        var result = mockMvc.get().uri("/products").exchange();

        assertThat(result).hasStatusOk().bodyText().contains("No products have been submitted yet.");
    }

    private static final RatingSummaryDto NO_RATINGS = new RatingSummaryDto(
            null,
            0L,
            List.of(
                    new StarShareDto(5, 0),
                    new StarShareDto(4, 0),
                    new StarShareDto(3, 0),
                    new StarShareDto(2, 0),
                    new StarShareDto(1, 0)));

    private void stubDetail() {
        var product = new ProductDto(
                7L,
                2L,
                "TaskFlow",
                "Minimalist task manager",
                "A focused task manager.\nBuilt for small teams.",
                new CategoryDto(2L, "Productivity", "productivity"),
                "https://taskflow.example.com",
                null,
                Instant.now().minus(java.time.Duration.ofDays(90)),
                null,
                0L);
        when(productService.findById(7L)).thenReturn(Optional.of(product));
        when(reviewService.ratingSummary(7L)).thenReturn(NO_RATINGS);
        when(usersAPI.findNameById(2L)).thenReturn(Optional.of("Marco Silva"));
    }

    @Test
    void anonymousVisitorSeesProductDetails() {
        stubDetail();

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .hasViewName("products/detail")
                .bodyText()
                .contains("Productivity")
                .contains("TaskFlow")
                .contains("Minimalist task manager")
                .contains("A focused task manager.")
                .contains("Built by Marco Silva")
                .contains("Submitted 3 months ago");
    }

    @Test
    void websiteLinkOpensInNewTab() {
        stubDetail();

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .bodyText()
                .contains("href=\"https://taskflow.example.com\"")
                .contains("target=\"_blank\"")
                .contains("rel=\"noopener noreferrer\"");
    }

    @Test
    void pageLinksBackToListAndOffersWriteReview() {
        stubDetail();

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .bodyText()
                .contains("href=\"/products\"")
                .contains("Write a review")
                .contains("href=\"/products/7/review\"");
    }

    @Test
    void nonExistentProductReturnsNotFoundPage() {
        when(productService.findById(999L)).thenReturn(Optional.empty());

        var result = mockMvc.get().uri("/products/999").exchange();

        assertThat(result).hasStatus(404).hasViewName("error/404");
    }

    @Test
    void submitRouteIsNotShadowedByProductIdRoute() {
        var result = mockMvc.get().uri("/products/submit").exchange();

        assertThat(result).hasStatus3xxRedirection();
        assertThat(result.getResponse().getRedirectedUrl()).endsWith("/login");
    }

    private static ReviewDto review(Long id, Long reviewerId, String liked, String improved, Instant createdAt) {
        return new ReviewDto(id, 7L, reviewerId, 4, liked, improved, createdAt);
    }

    @Test
    void anonymousVisitorSeesReviewsWithNameAgeAndBothTexts() {
        stubDetail();
        var now = Instant.now();
        when(reviewService.listReviews(7L))
                .thenReturn(List.of(
                        review(2L, 11L, "Clean UI", "Would love dark mode", now.minus(java.time.Duration.ofDays(14))),
                        review(
                                1L,
                                12L,
                                "Great shortcuts",
                                "Slow on old phones",
                                now.minus(java.time.Duration.ofDays(21)))));
        when(usersAPI.findNamesByIds(java.util.Set.of(11L, 12L)))
                .thenReturn(java.util.Map.of(11L, "Priya Nair", 12L, "Marcus Tan"));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("Priya N.")
                .contains("Marcus T.")
                .contains("2 weeks ago")
                .contains("3 weeks ago")
                .contains("What they liked")
                .contains("Clean UI")
                .contains("Could be improved")
                .contains("Would love dark mode")
                .doesNotContain("Priya Nair");
    }

    @Test
    void reviewsAreRenderedInTheOrderTheyAreProvidedMostRecentFirst() {
        stubDetail();
        var now = Instant.now();
        when(reviewService.listReviews(7L))
                .thenReturn(List.of(
                        review(2L, 11L, "Newest liked", "x", now.minusSeconds(60)),
                        review(1L, 12L, "Oldest liked", "y", now.minusSeconds(600))));
        when(usersAPI.findNamesByIds(java.util.Set.of(11L, 12L)))
                .thenReturn(java.util.Map.of(11L, "Priya Nair", 12L, "Marcus Tan"));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result).bodyText().matches("(?s).*Newest liked.*Oldest liked.*");
    }

    @Test
    void productWithoutReviewsShowsNoReviewEntriesAndDoesNotError() {
        stubDetail();
        when(reviewService.listReviews(7L)).thenReturn(List.of());

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("TaskFlow")
                .doesNotContain("data-testid=\"review\"")
                .doesNotContain("What they liked");
    }

    @Test
    void reviewFromAnUnknownUserShowsAnonymous() {
        stubDetail();
        when(reviewService.listReviews(7L)).thenReturn(List.of(review(1L, 99L, "Liked it", "Nothing", Instant.now())));
        when(usersAPI.findNamesByIds(java.util.Set.of(99L))).thenReturn(java.util.Map.of());

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result).hasStatusOk().bodyText().contains("Anonymous");
    }

    @Test
    void reviewTextIsEscaped() {
        stubDetail();
        when(reviewService.listReviews(7L))
                .thenReturn(List.of(review(1L, 11L, "<script>alert(1)</script>", "ok", Instant.now())));
        when(usersAPI.findNamesByIds(java.util.Set.of(11L))).thenReturn(java.util.Map.of(11L, "Priya Nair"));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .bodyText()
                .doesNotContain("<script>alert(1)</script>")
                .contains("&lt;script&gt;");
    }

    @Test
    void ratingPanelShowsAverageCountAndPercentagePerStarLevel() {
        stubDetail();
        when(reviewService.ratingSummary(7L))
                .thenReturn(new RatingSummaryDto(
                        4.5,
                        12L,
                        List.of(
                                new StarShareDto(5, 60),
                                new StarShareDto(4, 25),
                                new StarShareDto(3, 10),
                                new StarShareDto(2, 5),
                                new StarShareDto(1, 0))));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("4.5")
                .contains("/ 5")
                .contains("Based on 12 reviews")
                .contains("5★")
                .contains("60%")
                .contains("width:60%")
                .contains("25%")
                .contains("10%")
                .contains("5%")
                .contains("1★")
                .contains("0%");
    }

    @Test
    void ratingPanelOfUnreviewedProductShowsZeroReviewsZeroPercentAndNoAverage() {
        stubDetail();

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("Based on 0 reviews")
                .contains("0%")
                .doesNotContain("/ 5")
                .doesNotContain("fa-star");
    }

    @Test
    void ratingPanelUsesSingularForOneReview() {
        stubDetail();
        when(reviewService.ratingSummary(7L))
                .thenReturn(new RatingSummaryDto(
                        5.0,
                        1L,
                        List.of(
                                new StarShareDto(5, 100),
                                new StarShareDto(4, 0),
                                new StarShareDto(3, 0),
                                new StarShareDto(2, 0),
                                new StarShareDto(1, 0))));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .bodyText()
                .contains("Based on 1 review<")
                .contains("5.0")
                .contains("100%");
    }

    private void stubReviewCount(long count) {
        when(reviewService.ratingSummary(7L)).thenReturn(new RatingSummaryDto(4.0, count, NO_RATINGS.distribution()));
    }

    @Test
    void aiSummaryIsShownToAnonymousVisitorWithItsReviewCount() {
        stubDetail();
        stubReviewCount(12);
        when(summaryService.findSummary(7L))
                .thenReturn(Optional.of(new ProductSummaryDto("Clean interface", "Needs dark mode", 12)));

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("AI Summary")
                .contains("Generated from 12 reviews")
                .contains("Clean interface")
                .contains("Needs dark mode")
                .doesNotContain("AI summary not available yet.");
    }

    @Test
    void aiSummaryCountIsSingularForOneReview() {
        stubDetail();
        when(summaryService.findSummary(7L)).thenReturn(Optional.of(new ProductSummaryDto("a", "b", 1)));

        assertThat(mockMvc.get().uri("/products/7").exchange()).bodyText().contains("Generated from 1 review<");
    }

    @Test
    void unavailableMessageStatesHowManyReviewsAreNeededBelowThree() {
        stubDetail();
        stubReviewCount(2);
        when(summaryService.findSummary(7L)).thenReturn(Optional.empty());

        var result = mockMvc.get().uri("/products/7").exchange();

        assertThat(result)
                .hasStatusOk()
                .bodyText()
                .contains("AI summary not available yet.")
                .contains("needs at least 3 reviews")
                .contains("It currently has 2.");
    }

    @Test
    void unavailableMessageForProductWithoutReviewsSaysItHasZero() {
        stubDetail();
        when(summaryService.findSummary(7L)).thenReturn(Optional.empty());

        assertThat(mockMvc.get().uri("/products/7").exchange())
                .bodyText()
                .contains("AI summary not available yet.")
                .contains("It currently has 0.");
    }

    @Test
    void unavailableMessageWithEnoughReviewsOmitsTheMinimumExplanation() {
        stubDetail();
        stubReviewCount(3);
        when(summaryService.findSummary(7L)).thenReturn(Optional.empty());

        assertThat(mockMvc.get().uri("/products/7").exchange())
                .bodyText()
                .contains("AI summary not available yet.")
                .doesNotContain("needs at least");
    }
}
