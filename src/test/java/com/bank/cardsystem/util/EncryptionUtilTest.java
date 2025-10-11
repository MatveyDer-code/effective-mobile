package com.bank.cardsystem.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EncryptionUtilTest {

    @Test
    void shouldEncryptAndDecryptCorrectly() {
        String original = "1234-5678-9012-3456";
        String encrypted = EncryptionUtil.encrypt(original);
        String decrypted = EncryptionUtil.decrypt(encrypted);

        assertEquals(original, decrypted);
    }

    @Test
    void shouldThrowRuntimeExceptionOnInvalidInput() {
        assertThrows(RuntimeException.class, () -> EncryptionUtil.encrypt(null));

        assertThrows(RuntimeException.class, () -> EncryptionUtil.decrypt("invalid-encrypted-string"));
    }
}