package dev.hrutishaa.tokenspend.fingerprint;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Client-side helper for fingerprinting a prompt before it leaves the project.
 * The ingest API accepts the hash and simhash only. It has no field for prompt text.
 */
public final class PromptSimHash {

    private PromptSimHash() {
    }

    public static String normalize(String prompt) {
        if (prompt == null) {
            return "";
        }
        return prompt.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public static String sha256(String prompt) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(normalize(prompt).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public static long hash(String prompt) {
        String normalized = normalize(prompt);
        if (normalized.isEmpty()) {
            return 0L;
        }
        int[] bits = new int[64];
        for (String token : normalized.split(" ")) {
            if (token.isEmpty()) {
                continue;
            }
            long mixed = mix(token);
            for (int bit = 0; bit < 64; bit++) {
                bits[bit] += ((mixed >>> bit) & 1L) == 1L ? 1 : -1;
            }
        }
        long value = 0L;
        for (int bit = 0; bit < 64; bit++) {
            if (bits[bit] > 0) {
                value |= (1L << bit);
            }
        }
        return value;
    }

    public static int hammingDistance(long left, long right) {
        return Long.bitCount(left ^ right);
    }

    public static String toHex(long value) {
        String hex = Long.toUnsignedString(value, 16);
        return "0".repeat(16 - hex.length()) + hex;
    }

    private static long mix(String token) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < token.length(); i++) {
            hash ^= token.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
