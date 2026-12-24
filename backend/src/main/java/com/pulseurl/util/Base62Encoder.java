package com.pulseurl.util;

public final class Base62Encoder {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length();
    private static final long OFFSET = 238_328L; // 62^3 -> ensures at least 4-char codes from id = 1

    private Base62Encoder() {}

    public static String encode(long id) {
        if (id < 1) {
            throw new IllegalArgumentException("ID must be positive");
        }
        long value = id + OFFSET;
        StringBuilder sb = new StringBuilder();
        while (value > 0) {
            int remainder = (int) (value % BASE);
            sb.append(ALPHABET.charAt(remainder));
            value /= BASE;
        }
        return sb.reverse().toString();
    }

    public static long decode(String shortCode) {
        long value = 0;
        for (int i = 0; i < shortCode.length(); i++) {
            int idx = ALPHABET.indexOf(shortCode.charAt(i));
            if (idx < 0) {
                throw new IllegalArgumentException("Invalid Base62 character: " + shortCode.charAt(i));
            }
            value = value * BASE + idx;
        }
        return value - OFFSET;
    }
}
