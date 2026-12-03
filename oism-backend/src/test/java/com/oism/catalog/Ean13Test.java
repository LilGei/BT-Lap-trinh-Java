package com.oism.catalog;

import com.oism.application.dto.AuthUser.*;

import com.oism.application.service.Ean13;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Ean13Test {
    @Test
    void knownValidCodeIsAccepted() {
        assertTrue(Ean13.isValid("4006381333931"));   // mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ EAN-13 mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â«u phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢ biÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿n
    }

    @Test
    void wrongCheckDigitOrFormatIsRejected() {
        assertFalse(Ean13.isValid("4006381333932"));
        assertFalse(Ean13.isValid("400638133393"));    // 12 sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“
        assertFalse(Ean13.isValid("40063813339A1"));
        assertFalse(Ean13.isValid(null));
    }

    @Test
    void generatedInternalCodesAreValidAndUseInternalPrefix() {
        for (int i = 0; i < 200; i++) {
            String code = Ean13.generateInternal();
            assertEquals(13, code.length());
            assertTrue(code.startsWith("29"));
            assertTrue(Ean13.isValid(code), code);
        }
    }
}
