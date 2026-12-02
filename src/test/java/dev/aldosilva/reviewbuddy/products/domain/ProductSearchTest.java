package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;

import dev.aldosilva.reviewbuddy.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Exercises search and category filtering against the seeded Postgres data. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ProductSearchTest {

    @Autowired
    private ProductService productService;

    private List<String> names(String q, String category) {
        return productService.listProducts(1, 50, q, category, "name_asc").data().stream()
                .map(p -> p.name())
                .toList();
    }

    @Test
    void searchMatchesNameCaseInsensitively() {
        assertThat(names("TASKFLOW", null)).containsExactly("TaskFlow");
    }

    @Test
    void searchMatchesTagline() {
        assertThat(names("outline-first", null)).containsExactly("DraftLine");
    }

    @Test
    void searchDoesNotMatchDescriptionOnlyText() {
        // "typewriter" appears only in Inkwell's description.
        assertThat(names("typewriter", null)).isEmpty();
    }

    @Test
    void categoryFilterShowsOnlyThatCategory() {
        assertThat(names(null, "writing")).containsExactly("DraftLine", "Inkwell");
    }

    @Test
    void searchAndCategoryCanBeCombined() {
        assertThat(names("ink", null)).containsExactly("InkSketch", "Inkwell");
        assertThat(names("ink", "writing")).containsExactly("Inkwell");
    }

    @Test
    void noMatchYieldsEmptyResult() {
        assertThat(names("zzz-no-such-product", null)).isEmpty();
    }

    @Test
    void likeWildcardsAreTreatedAsLiteralText() {
        assertThat(names("%", null)).isEmpty();
        assertThat(names("_", null)).isEmpty();
    }

    @Test
    void noFiltersListsEveryProduct() {
        assertThat(names(null, null)).hasSizeGreaterThanOrEqualTo(12);
    }

    @Test
    void otherCategoryExists() {
        assertThat(productService.listCategories()).extracting("slug").contains("other");
    }
}
