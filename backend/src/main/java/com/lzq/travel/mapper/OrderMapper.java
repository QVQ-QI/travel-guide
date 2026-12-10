package com.lzq.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lzq.travel.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {
    /** 已支付订单总金额（运营统计） */
    @Select("SELECT IFNULL(SUM(pay_amount), 0) FROM orders WHERE status IN (1,3)")
    BigDecimal sumPaidAmount();
}
