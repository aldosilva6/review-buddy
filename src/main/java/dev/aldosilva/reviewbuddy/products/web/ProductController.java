package dev.aldosilva.reviewbuddy.products.web;

import dev.aldosilva.reviewbuddy.products.domain.ProductService;
import dev.aldosilva.reviewbuddy.products.domain.ProductSummaryService;
import dev.aldosilva.reviewbuddy.products.domain.ReviewService;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateProductCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ReviewDto;
import dev.aldosilva.reviewbuddy.shared.BadRequestException;
import dev.aldosilva.reviewbuddy.shared.DisplayName;
import dev.aldosilva.reviewbuddy.shared.RelativeTime;
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import dev.aldosilva.reviewbuddy.users.UsersAPI;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Created by aldo on Nov, 2026
 */
@Controller
class ProductController {

    private static final int PAGE_SIZE = 6;

    private final ProductService productService;

    private final UsersAPI usersAPI;
    private final ReviewService reviewService;
    private final ProductSummaryService summaryService;

    ProductController(
            ProductService productService,
            ReviewService reviewService,
            ProductSummaryService summaryService,
            UsersAPI usersAPI) {
        this.productService = productService;
        this.reviewService = reviewService;
        this.summaryService = summaryService;
        this.usersAPI = usersAPI;
    }

    @GetMapping("/products/{id:[0-9]+}")
    String detail(@PathVariable Long id, Model model) {
        var product = productService
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        model.addAttribute("product", product);
        model.addAttribute("makerName", usersAPI.findNameById(product.makerId()).orElse("Unknown maker"));
        model.addAttribute("submittedAgo", RelativeTime.ago(product.createdAt(), Instant.now()));
        var ratingSummary = reviewService.ratingSummary(id);
        model.addAttribute("ratingSummary", ratingSummary);
        model.addAttribute("aiSummary", summaryService.findSummary(id).orElse(null));
        model.addAttribute("summaryMinReviews", ProductSummaryService.MIN_REVIEWS);
        model.addAttribute("needsMoreReviews", ratingSummary.reviewCount() < ProductSummaryService.MIN_REVIEWS);
        model.addAttribute("reviews", reviewViews(reviewService.listReviews(id)));
        return "products/detail";
    }

    private List<ReviewView> reviewViews(List<ReviewDto> reviews) {
        var names = usersAPI.findNamesByIds(
                reviews.stream().map(ReviewDto::reviewerId).collect(Collectors.toSet()));
        var now = Instant.now();
        return reviews.stream()
                .map(r -> new ReviewView(
                        DisplayName.abbreviate(names.get(r.reviewerId())),
                        RelativeTime.ago(r.createdAt(), now),
                        r.liked(),
                        r.improved()))
                .toList();
    }

    @GetMapping("/products/submit")
    String submitForm(Model model) {
        model.addAttribute("product", new SubmitProductRequest("", "", "", "", "", ""));
        model.addAttribute("categories", productService.listCategories());
        return "products/submit";
    }

    @PostMapping("/products/submit")
    String submit(
            @ModelAttribute("product") @Valid SubmitProductRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            var makerId = usersAPI.getCurrentUserId().orElseThrow(() -> new AccessDeniedException("Access denied"));
            try {
                productService.createProduct(new CreateProductCmd(
                        makerId,
                        request.name(),
                        request.tagline(),
                        request.description(),
                        request.category(),
                        request.url(),
                        request.cover()));
                redirectAttributes.addFlashAttribute("successMessage", "Your product has been submitted.");
                return "redirect:/products";
            } catch (BadRequestException e) {
                bindingResult.rejectValue("category", "category.unknown", "Select a valid category");
            }
        }
        model.addAttribute("categories", productService.listCategories());
        return "products/submit";
    }

    @GetMapping("/products")
    String list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "newest") String sort,
            Model model) {
        var query = StringUtils.hasText(q) ? q.trim() : null;
        var categorySlug = StringUtils.hasText(category) ? category : null;

        model.addAttribute("products", productService.listProducts(page, PAGE_SIZE, query, categorySlug, sort));
        model.addAttribute("categories", productService.listCategories());
        model.addAttribute("q", query);
        model.addAttribute("category", categorySlug);
        model.addAttribute("sort", sort);
        return "products/list";
    }
}
