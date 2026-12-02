package dev.aldosilva.reviewbuddy;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Principal exposing getName(), as the layout's user menu expects of the real SecurityUser. */
public class NamedTestUser extends User {

    public NamedTestUser() {
        super("ana@example.com", "x", List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    public String getName() {
        return "Ana";
    }
}
