package com.sumpositive.common.util;

import com.sumpositive.common.constants.AppConstants;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

public final class KeyGeneratorUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int DEFAULT_SEQUENCE_DIGITS = 3;

    private KeyGeneratorUtil() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static String formatTicketCode(String prefix, long sequenceNumber) {
        String resolvedPrefix = (prefix == null || prefix.isBlank())
                ? AppConstants.DEFAULT_TICKET_PREFIX
                : prefix.trim().toUpperCase(Locale.ROOT);
        return String.format("%s-%0" + DEFAULT_SEQUENCE_DIGITS + "d", resolvedPrefix, sequenceNumber);
    }

    public static String formatSupportRequestCode(String prefix, long sequenceNumber) {
        String resolvedPrefix = (prefix == null || prefix.isBlank())
                ? AppConstants.DEFAULT_SUPPORT_PREFIX
                : prefix.trim().toUpperCase(Locale.ROOT);
        return String.format("%s-%0" + DEFAULT_SEQUENCE_DIGITS + "d", resolvedPrefix, sequenceNumber);
    }

    public static String normalizeProjectKey(String rawKey) {
        if (rawKey == null) {
            return null;
        }
        return rawKey.trim().toUpperCase(Locale.ROOT);
    }

    public static String generateInvitationToken() {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}