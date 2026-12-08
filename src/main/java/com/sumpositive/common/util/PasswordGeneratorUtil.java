package com.sumpositive.common.util;

import java.security.SecureRandom;

public final class PasswordGeneratorUtil {

    private static final String CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%&*!";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGeneratorUtil() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static String generateRandomPassword(int length) {
        int safeLength = Math.max(length, 10);
        StringBuilder sb = new StringBuilder(safeLength);
        for (int i = 0; i < safeLength; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}