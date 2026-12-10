package com.lzq.travel.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public Result<?> business(BusinessException e) { return Result.fail(e.getCode(), e.getMessage()); }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<?> valid(Exception e) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException m && !m.getBindingResult().getAllErrors().isEmpty())
            msg = m.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return Result.fail(400, msg);
    }

    /**
     * 数据库完整性约束异常（物理外键 RESTRICT / 唯一索引冲突）。
     * 加外键后，删除被引用的数据会抛此异常；这里翻译成业务语义返回，
     * 避免前端只看到一句 "服务器内部错误：Cannot delete or update a parent row"。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<?> integrity(DataIntegrityViolationException e) {
        String detail = e.getMostSpecificCause().getMessage();
        log.warn("数据库完整性约束拦截：{}", detail);
        String msg;
        if (detail == null) {
            msg = "数据关联校验未通过，操作已取消";
        } else if (detail.contains("Cannot delete or update a parent row")) {
            msg = "该记录已被其他业务数据引用，无法删除；如不再使用请改为下架或禁用";
        } else if (detail.contains("Cannot add or update a child row")) {
            msg = "关联的数据不存在，请刷新页面后重试";
        } else if (detail.contains("Duplicate entry")) {
            msg = "数据已存在，请勿重复提交";
        } else {
            msg = "数据关联校验未通过，操作已取消";
        }
        return Result.fail(409, msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<?> other(Exception e, HttpServletRequest req) {
        log.error("请求 {} 发生异常", req.getRequestURI(), e);
        return Result.fail(500, "服务器内部错误：" + e.getMessage());
    }
}
