package com.example.url_shortener.service;



/** Encodes a positive long into a compact base62 string (0-9, a-z, A-Z). */
final class Base62 {
    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Base62() {}

    static String encode(long value) {
        if (value <= 0) throw new IllegalArgumentException("value must be positive");
        StringBuilder sb = new StringBuilder();
        while (value > 0) {
            sb.append(ALPHABET.charAt((int) (value % 62)));
            value /= 62;
        }
        return sb.reverse().toString();
    }
}
