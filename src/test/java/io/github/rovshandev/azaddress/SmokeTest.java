package io.github.rovshandev.azaddress;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Verifies the build setup only (JUnit, AssertJ, Java version). Remove once real tests exist. */
class SmokeTest {

    @Test
    void runsOnJava21OrNewer() {
        assertThat(Runtime.version().feature()).isGreaterThanOrEqualTo(21);
    }
}
