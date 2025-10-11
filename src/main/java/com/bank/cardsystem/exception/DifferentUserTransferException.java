
package com.bank.cardsystem.exception;

public class DifferentUserTransferException extends RuntimeException {
    public DifferentUserTransferException(String message) {
        super(message);
    }
}
