package com.lzq.travel.dto;
import lombok.Data;
@Data
public class CommentDTO {
    private Long guideId;
    private Long parentId;
    private String content;
}
