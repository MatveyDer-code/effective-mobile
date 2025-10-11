package com.bank.cardsystem.util;

public class CardMaskUtil {

    private CardMaskUtil() {}

    public static String maskNumber(String number) {
        if (number == null || number.length() < 4) {
            return "****";
        }
        return "**** **** **** " + number.substring(number.length() - 4);
    }
}
