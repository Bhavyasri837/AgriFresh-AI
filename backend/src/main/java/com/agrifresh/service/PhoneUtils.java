package com.agrifresh.service;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

public class PhoneUtils {

    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d+");

    /**
     * Normalizes phone numbers to a consistent format.
     * E.g. Indian numbers "9876543210", "09876543210", "+91 98765 43210" -> "+919876543210".
     */
    public static String normalizePhoneNumber(String rawPhone) {
        if (!StringUtils.hasText(rawPhone)) {
            return rawPhone;
        }

        String cleaned = rawPhone.trim().replaceAll("[\\s\\-\\(\\)]", "");

        if (cleaned.startsWith("+91")) {
            cleaned = cleaned.substring(3);
        } else if (cleaned.startsWith("91") && cleaned.length() == 12) {
            cleaned = cleaned.substring(2);
        } else if (cleaned.startsWith("0") && cleaned.length() == 11) {
            cleaned = cleaned.substring(1);
        }

        if (cleaned.startsWith("+")) {
            String digits = cleaned.substring(1);
            if (DIGITS_ONLY.matcher(digits).matches() && digits.length() >= 10 && digits.length() <= 15) {
                return cleaned;
            }
        }

        if (DIGITS_ONLY.matcher(cleaned).matches()) {
            if (cleaned.length() == 10) {
                return "+91" + cleaned;
            } else if (cleaned.length() > 10 && cleaned.length() <= 15) {
                return "+" + cleaned;
            }
        }

        return rawPhone.trim();
    }

    public static boolean isValidPhoneNumber(String rawPhone) {
        if (!StringUtils.hasText(rawPhone)) {
            return false;
        }
        String normalized = normalizePhoneNumber(rawPhone);
        if (!normalized.startsWith("+")) {
            return false;
        }
        String digits = normalized.substring(1);
        return DIGITS_ONLY.matcher(digits).matches() && digits.length() >= 10 && digits.length() <= 15;
    }
}
