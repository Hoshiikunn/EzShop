package cn.hoshiikunn.ezshop.exception;

import cn.hoshiikunn.ezshop.result.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 全局异常 客户端错误 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("全局异常 客户端错误")
public class GlobalExceptionHandlerClientErrorTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Content-Type 不支持 回 400")
    void mediaTypeNotSupported() {
        Result<Void> r = handler.handleHttpMediaTypeNotSupported(
                new HttpMediaTypeNotSupportedException(MediaType.APPLICATION_FORM_URLENCODED,
                        Collections.singletonList(MediaType.APPLICATION_JSON)));

        assertEquals(400, r.getCode());
        assertEquals("请求内容类型不支持", r.getMsg());
    }

    @Test
    @DisplayName("请求体不可解析 回 400")
    void messageNotReadable() {
        Result<Void> r = handler.handleHttpMessageNotReadable(
                new HttpMessageNotReadableException("JSON parse error", (HttpInputMessage) null));

        assertEquals(400, r.getCode());
        assertEquals("请求体格式错误", r.getMsg());
    }

    @Test
    @DisplayName("缺少必填参数 回 400 并带参数名")
    void missingParameter() {
        Result<Void> r = handler.handleMissingServletRequestParameter(
                new MissingServletRequestParameterException("file", "MultipartFile"));

        assertEquals(400, r.getCode());
        assertEquals("缺少必填参数：file", r.getMsg());
    }

    @Test
    @DisplayName("请求方法不支持 回 400")
    void methodNotSupported() {
        Result<Void> r = handler.handleHttpRequestMethodNotSupported(
                new HttpRequestMethodNotSupportedException("GET"));

        assertEquals(400, r.getCode());
        assertEquals("请求方法不支持", r.getMsg());
    }

    @Test
    @DisplayName("未知异常仍兜底 500")
    void unknownStillFallsBack() {
        Result<Void> r = handler.handleException(new RuntimeException("boom"));

        assertEquals(500, r.getCode());
    }
}
