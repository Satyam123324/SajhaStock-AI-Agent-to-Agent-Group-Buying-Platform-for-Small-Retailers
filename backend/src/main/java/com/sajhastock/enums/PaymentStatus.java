package com.sajhastock.enums;

public enum PaymentStatus {
    CREATED,        // UPI collect / order created at gateway
    PENDING,        // awaiting shop action
    PAID,           // captured
    FAILED,
    REFUNDED
}
