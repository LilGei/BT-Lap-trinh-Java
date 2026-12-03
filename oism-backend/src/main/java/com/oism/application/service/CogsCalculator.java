package com.oism.application.service;

import com.oism.application.dto.AuthUser.*;


import java.math.BigDecimal;
import java.math.RoundingMode;

/** CÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â©c thuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§n (khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¥ thuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢c Spring/DB) ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ dÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¦ unit test. FR-COST-01. */
public final class CogsCalculator {
    private CogsCalculator() {}

    /** New Cost = (OldStock*OldCost + ImportQty*ImportPrice) / (OldStock + ImportQty), lÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â m trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²n 4 chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¯ sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“. */
    public static BigDecimal weightedAverage(int oldStock, BigDecimal oldCost, int importQty, BigDecimal importPrice) {
        if (importQty <= 0) throw new IllegalArgumentException("importQty must be > 0");
        if (importPrice == null || importPrice.signum() < 0) throw new IllegalArgumentException("invalid importPrice");
        int stock = Math.max(0, oldStock);                       // tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢m/0 coi nhÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â° 0
        BigDecimal cost = oldCost == null ? BigDecimal.ZERO : oldCost;
        BigDecimal total = BigDecimal.valueOf((long) stock + importQty);
        BigDecimal numerator = cost.multiply(BigDecimal.valueOf(stock))
                .add(importPrice.multiply(BigDecimal.valueOf(importQty)));
        return numerator.divide(total, 4, RoundingMode.HALF_UP);
    }
}
