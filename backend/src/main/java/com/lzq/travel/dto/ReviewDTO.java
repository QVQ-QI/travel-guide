package com.lzq.travel.dto;

import lombok.Data;
import java.util.List;

@Data
public class ReviewDTO {
    private Long orderId;
    private Long orderItemId;
    private Integer rating;
    private Integer scoreService;
    private Integer scoreValue;
    private String content;
    private List<String> images;
    private Boolean anonymous;
}
