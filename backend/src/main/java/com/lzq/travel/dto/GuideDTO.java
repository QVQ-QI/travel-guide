package com.lzq.travel.dto;
import lombok.Data;
import java.util.List;
@Data
public class GuideDTO {
    private Long id;
    private String title;
    private String summary;
    private String content;
    private String coverImage;
    private Long categoryId;
    private Long destinationId;
    private Integer status;
    private List<String> images;
    private List<Long> tagIds;
}
