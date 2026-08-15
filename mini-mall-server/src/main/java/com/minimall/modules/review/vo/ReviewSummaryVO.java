package com.minimall.modules.review.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
public class ReviewSummaryVO {
    private long total;
    private BigDecimal avgRating;
    /** star -> count, e.g. {1:2, 2:0, 3:5, 4:8, 5:20} */
    private Map<Integer, Long> starCounts;
}
