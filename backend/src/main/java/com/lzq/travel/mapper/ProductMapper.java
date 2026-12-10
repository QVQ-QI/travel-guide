package com.lzq.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lzq.travel.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    /** 原子扣库存：库存不足时影响行数为0，防超卖 */
    @Update("UPDATE product SET stock = stock - #{n} WHERE id = #{id} AND stock >= #{n}")
    int deductStock(@Param("id") Long id, @Param("n") Integer n);

    /** 回滚库存 */
    @Update("UPDATE product SET stock = stock + #{n} WHERE id = #{id}")
    int restoreStock(@Param("id") Long id, @Param("n") Integer n);

    /** 增加销量 */
    @Update("UPDATE product SET sales = sales + #{n} WHERE id = #{id}")
    int increaseSales(@Param("id") Long id, @Param("n") Integer n);

    /** 退款时回滚销量，GREATEST 兜底防止历史脏数据把销量减成负数 */
    @Update("UPDATE product SET sales = GREATEST(sales - #{n}, 0) WHERE id = #{id}")
    int decreaseSales(@Param("id") Long id, @Param("n") Integer n);
}
