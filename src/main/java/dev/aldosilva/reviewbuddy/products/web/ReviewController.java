package dev.aldosilva.reviewbuddy.products.web;

import dev.aldosilva.reviewbuddy.products.domain.ProductService;
import dev.aldosilva.reviewbuddy.products.domain.ReviewService;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import dev.aldosilva.reviewbuddy.users.UsersAPI;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class ReviewController {

    private final ProductService productService;
    private final ReviewService reviewService;
    private final UsersAPI usersAPI;

    ReviewController(ProductService productService, ReviewService reviewService, UsersAPI usersAPI) {
        this.productService = productService;
        this.reviewService = reviewService;
        this.usersAPI = usersAPI;
    }

    @GetMapping("/products/{id:[0-9]+}/review")
    String form(@PathVariable Long id, Model model) {
        model.addAttribute("product", findProduct(id));
        model.addAttribute("review", new SubmitReviewRequest(null, "", ""));
        return "products/review-form";
    }

    @PostMapping("/products/{id:[0-9]+}/review")
    String submit(
            @PathVariable Long id,
            @ModelAttribute("review") @Valid SubmitReviewRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        var product = findProduct(id);
        if (!bindingResult.hasErrors()) {
            var reviewerId = usersAPI.getCurrentUserId().orElseThrow(() -> new AccessDeniedException("Access denied"));
            try {
                reviewService.createReview(
                        new CreateReviewCmd(id, reviewerId, request.rating(), request.liked(), request.improved()));
                redirectAttributes.addFlashAttribute("successMessage", "Thanks! Your review was submitted.");
                return "redirect:/products/" + id;
            } catch (CannotReviewOwnProductException e) {
                model.addAttribute("errorMessage", "You can't review your own product.");
            } catch (AlreadyReviewedException e) {
                model.addAttribute("errorMessage", "You have already reviewed this product.");
            }
        }
        model.addAttribute("product", product);
        return "products/review-form";
    }

    private ProductDto findProduct(Long id) {
        return productService.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }
}
