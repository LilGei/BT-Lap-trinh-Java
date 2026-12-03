package com.oism.application.dto;

import com.oism.application.dto.AuthUser.*;


import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Khung phÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢n trang dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng chung cho mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi API danh sÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ch (BE1/BE2/BE3 cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng). */
public record PageDto<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageDto<T> of(Page<T> p) {
        return new PageDto<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    public static <E, T> PageDto<T> of(Page<E> p, Function<E, T> mapper) {
        return new PageDto<>(p.getContent().stream().map(mapper).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    /** GiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi hÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡n size 1..100 ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh client kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â©o cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ng. */
    public static int clampSize(int size) { return Math.min(Math.max(size, 1), 100); }
}
