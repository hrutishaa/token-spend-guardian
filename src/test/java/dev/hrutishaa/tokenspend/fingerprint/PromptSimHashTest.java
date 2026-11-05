package dev.hrutishaa.tokenspend.fingerprint;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PromptSimHashTest {

    @Test
    void normalizesAndHashesPromptText() {
        assertThat(PromptSimHash.normalize("  Hello   WORLD ")).isEqualTo("hello world");
        assertThat(PromptSimHash.sha256(" Hello ")).isEqualTo(
                "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824");
        assertThat(PromptSimHash.hash("alpha beta gamma")).isEqualTo(PromptSimHash.hash("  ALPHA   beta gamma "));
        assertThat(PromptSimHash.hash("")).isZero();
        assertThat(PromptSimHash.hammingDistance(PromptSimHash.hash("alpha beta"), PromptSimHash.hash("alpha beta")))
                .isZero();
        assertThat(PromptSimHash.hammingDistance(
                PromptSimHash.hash("alpha beta gamma delta"),
                PromptSimHash.hash("zzzz yyyy xxxx wwww"))).isPositive();
    }

    @Test
    void padsSimhashHex() {
        assertThat(PromptSimHash.toHex(1L)).isEqualTo("0000000000000001");
        assertThat(SimHashes.parse("0x1")).isEqualTo(1L);
        assertThat(SimHashes.toHex(1L)).isEqualTo("0000000000000001");
    }
}
