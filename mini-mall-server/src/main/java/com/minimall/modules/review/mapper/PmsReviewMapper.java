package com.minimall.modules.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.modules.review.entity.PmsReview;
import com.minimall.modules.review.vo.ReviewVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface PmsReviewMapper extends BaseMapper<PmsReview> {

    @Select("SELECT r.*, u.nickname AS nickname FROM pms_review r " +
            "LEFT JOIN ums_user u ON r.user_id = u.id " +
            "WHERE r.product_id = #{productId} AND r.status = 1 AND r.deleted = 0 " +
            "ORDER BY r.create_time DESC")
    Page<ReviewVO> selectReviewVOs(Page<?> page, @Param("productId") Long productId);

    @Select("SELECT COUNT(*) FROM pms_review WHERE product_id = #{productId} AND status = 1 AND deleted = 0")
    long countByProduct(@Param("productId") Long productId);

    @Select("SELECT COALESCE(AVG(rating), 0) FROM pms_review WHERE product_id = #{productId} AND status = 1 AND deleted = 0")
    BigDecimal avgRatingByProduct(@Param("productId") Long productId);

    @Select("SELECT rating, COUNT(*) AS cnt FROM pms_review " +
            "WHERE product_id = #{productId} AND status = 1 AND deleted = 0 GROUP BY rating")
    List<Map<String, Object>> ratingCountsByProduct(@Param("productId") Long productId);
}
