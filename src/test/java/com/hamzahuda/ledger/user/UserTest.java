package com.hamzahuda.ledger.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void normaliseEmailTrimsAndLowercases() {
        assertThat(User.normaliseEmail("  Alice@Example.COM ")).isEqualTo("alice@example.com");
    }

    @Test
    void toStringNeverIncludesThePasswordHash() {
        User user = new User("alice@example.com", "super-secret-hash", Role.ADMIN);

        assertThat(user.toString())
                .contains("alice@example.com")
                .doesNotContain("super-secret-hash");
    }
}
