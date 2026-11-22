package dev.hrutishaa.tokenspend.fingerprint;

import dev.hrutishaa.tokenspend.api.BadRequestException;

public final class SimHashes {

    private SimHashes() {
    }

    public static Long parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String hex = raw;
        if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }
        if (hex.isEmpty() || hex.length() > 16 || !hex.matches("[0-9a-fA-F]+")) {
            throw new BadRequestException("promptSimhash must be a 64-bit hex value");
        }
        return Long.parseUnsignedLong(hex, 16);
    }

    public static String toHex(Long value) {
        return value == null ? null : PromptSimHash.toHex(value);
    }
}
