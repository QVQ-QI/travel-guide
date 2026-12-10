package com.lzq.travel.dto;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;
@Data
public class OrderDTO {
    /** 购物车结算：可一次带多个条目 */
    private List<Long> cartIds;
    /** 旧版单条目字段，保留兼容 */
    private Long cartId;
    private Long productId;
    private Integer quantity;
    /** 使用的用户券 ID，不传表示不用券 */
    private Long userCouponId;
    private String receiverName;
    private String receiverPhone;
    private LocalDate travelDate;
    private String remark;
}
