package dev.aldosilva.reviewbuddy;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTest {

    static ApplicationModules modules = ApplicationModules.of(ReviewBuddyApplication.class);

    @Test
    void verifyModuleStructure() {
        modules.verify();
    }

    @Test
    void shouldCreateModuleDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
