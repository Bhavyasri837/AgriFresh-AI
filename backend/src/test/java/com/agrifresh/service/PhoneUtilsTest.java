package com.agrifresh.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneUtilsTest {

    @Test
    void testNormalizeIndianPhoneNumber() {
        assertThat(PhoneUtils.normalizePhoneNumber("9876543210")).isEqualTo("+919876543210");
        assertThat(PhoneUtils.normalizePhoneNumber("09876543210")).isEqualTo("+919876543210");
        assertThat(PhoneUtils.normalizePhoneNumber("+91 98765 43210")).isEqualTo("+919876543210");
        assertThat(PhoneUtils.normalizePhoneNumber("+91-98765-43210")).isEqualTo("+919876543210");
        assertThat(PhoneUtils.normalizePhoneNumber("919876543210")).isEqualTo("+919876543210");
    }

    @Test
    void testIsValidPhoneNumber() {
        assertThat(PhoneUtils.isValidPhoneNumber("9876543210")).isTrue();
        assertThat(PhoneUtils.isValidPhoneNumber("+919876543210")).isTrue();
        assertThat(PhoneUtils.isValidPhoneNumber("123")).isFalse();
        assertThat(PhoneUtils.isValidPhoneNumber("abcdefghij")).isFalse();
        assertThat(PhoneUtils.isValidPhoneNumber("")).isFalse();
        assertThat(PhoneUtils.isValidPhoneNumber(null)).isFalse();
    }
}
