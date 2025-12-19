package com.example.assessment.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.UUID;

/**
 * Utility class for wallet-related operations
 */
public final class WalletUtils {

    private static final long MINOR_UNIT_MULTIPLIER = 100L;

    private WalletUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Convert major units (Naira) to minor units (Kobo)
     * Example: 10.50 -> 1050
     * @param majorUnits Amount in major units
     * @return Amount in minor units
     */
    public static Long toMinorUnits(BigDecimal majorUnits) {
        if (majorUnits == null) {
            return 0L;
        }
        return majorUnits.multiply(BigDecimal.valueOf(MINOR_UNIT_MULTIPLIER))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
    }

    /**
     * Convert minor units (Kobo) to major units (Naira)
     * Example: 1050 -> 10.50
     * @param minorUnits Amount in minor units
     * @return Amount in major units
     */
    public static BigDecimal toMajorUnits(Long minorUnits) {
        if (minorUnits == null) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(minorUnits)
                .divide(BigDecimal.valueOf(MINOR_UNIT_MULTIPLIER), 2, RoundingMode.HALF_UP);
    }

    /**
     * Format minor units to currency string
     * Example: 1050 -> "₦10.50"
     * @param minorUnits Amount in minor units
     * @return Formatted currency string
     */
    public static String formatCurrency(Long minorUnits) {
        BigDecimal majorUnits = toMajorUnits(minorUnits);
        return String.format("₦%.2f", majorUnits);
    }

    /**
     * Validate that amount is positive
     * @param amount Amount to validate
     * @throws IllegalArgumentException if amount is not positive
     */
    public static void validatePositiveAmount(Long amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }

    /**
     * Validate that balance is sufficient for operation
     * @param currentBalance Current wallet balance
     * @param requiredAmount Required amount for operation
     * @return true if sufficient, false otherwise
     */
    public static boolean hasSufficientBalance(Long currentBalance, Long requiredAmount) {
        return currentBalance != null && requiredAmount != null && currentBalance >= requiredAmount;
    }

    /**
     * Generate idempotency key from components
     * @param components Variable number of components
     * @return Generated idempotency key
     */
    public static String generateIdempotencyKey(String... components) {
        return String.join("_", components);
    }


    public static String generateIdempotencyKey() {
        return UUID.randomUUID().toString();
    }
}