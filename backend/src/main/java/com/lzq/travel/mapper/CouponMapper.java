package com.lzq.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lzq.travel.entity.Coupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {
    /**
     * 原子占用一张发行量：并发领券时靠这条 UPDATE 的唯一行锁串行化，
     * 影响行数为 0 就说明刚好被别人抢光了，无需先查后写。
     */
    @Update("UPDATE coupon SET taken = taken + 1 " +
            "WHERE id = #{id} AND status = 1 AND (total = 0 OR taken < total)")
    int takeOne(Long id);
}
