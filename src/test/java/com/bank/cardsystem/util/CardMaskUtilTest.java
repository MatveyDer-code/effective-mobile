package com.bank.cardsystem.util;

import org.junit.jupiter.api.Test;

import static com.bank.cardsystem.util.CardMaskUtil.maskNumber;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CardMaskUtilTest {

    @Test
    void shouldMaskCardNumberCorrectly() {
        String original = "1234567812345678";
        String masked = maskNumber(original);
        assertEquals("**** **** **** 5678", masked);
    }

    @Test
    void shouldReturnDefaultMaskForShortOrNullNumber() {
        assertEquals("****", maskNumber(null));
        assertEquals("****", maskNumber(""));
        assertEquals("****", maskNumber("123"));
    }
}