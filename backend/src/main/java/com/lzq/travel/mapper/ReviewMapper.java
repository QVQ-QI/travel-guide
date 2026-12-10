package com.lzq.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lzq.travel.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    /** 景点平均分（只统计显示中的评价），无评价返回 null */
    @Select("SELECT ROUND(AVG(rating), 1) FROM review WHERE spot_id = #{spotId} AND status = 1")
    BigDecimal avgRating(@Param("spotId") Long spotId);

    /** 景点有效评价数 */
    @Select("SELECT COUNT(*) FROM review WHERE spot_id = #{spotId} AND status = 1")
    int countBySpot(@Param("spotId") Long spotId);
}
