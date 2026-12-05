package com.oism.application.dto;

import com.oism.application.dto.AuthUser.*;

import com.oism.domain.model.Role;
import com.oism.infrastructure.security.CurrentUser;

import java.util.UUID;

/**
 * Principal cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a request ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ xÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â±c. {@link com.oism.security.CurrentUser} (cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a BE3) implement interface nÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â y
 * nÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âªn controller cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a BE1/BE2 dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng {@code @AuthenticationPrincipal AuthUser} cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²n BE3 dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng {@code CurrentUser}.
 */
public interface AuthUser {
    UUID tenantId();
    UUID userId();
    /** OWNER | STAFF | CASHIER (khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ tiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Ân tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ ROLE_). */
    String role();
}
