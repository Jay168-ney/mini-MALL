package com.minimall.modules.review.vo;

import com.minimall.modules.review.entity.PmsReview;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewVO extends PmsReview {
    private String nickname;
}
