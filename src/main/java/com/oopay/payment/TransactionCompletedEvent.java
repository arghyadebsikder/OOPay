package com.oopay.payment;

import java.util.UUID;

public record TransactionCompletedEvent(UUID transactionId, UUID userId, String title) {}
