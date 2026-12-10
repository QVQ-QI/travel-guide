package com.lzq.travel.controller;

import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {
    @Value("${app.upload.dir}") private String uploadDir;

    @PostMapping("/image")
    public Result<Map<String,String>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) throw new BusinessException("文件为空");
        String original = file.getOriginalFilename();
        String ext = original != null && original.contains(".") ? original.substring(original.lastIndexOf(".")) : ".jpg";
        if (!ext.matches("\\.(jpg|jpeg|png|gif|webp)$"))
            throw new BusinessException("仅支持 jpg/png/gif/webp 图片");
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            File dir = new File(uploadDir);
            if (!dir.exists()) dir.mkdirs();
            file.transferTo(new File(dir, name));
        } catch (Exception e) {
            throw new BusinessException("上传失败：" + e.getMessage());
        }
        return Result.ok(Map.of("url", "/uploads/" + name, "filename", name));
    }
}
