package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserQueryServiceFallbackTest {

    @Test
    void contactIsEmpty() {
        assertThat(new UserQueryServiceFallback().findContact(1L)).isEmpty();
    }
}
