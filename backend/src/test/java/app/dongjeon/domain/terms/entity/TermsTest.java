package app.dongjeon.domain.terms.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TermsTest {

    @Test
    void requiredUnlessGiven() {
        assertThat(Terms.builder().type(TermsType.SERVICE).build().isRequired()).isTrue();
        assertThat(Terms.builder().type(TermsType.MARKETING).required(false).build().isRequired()).isFalse();
    }
}
