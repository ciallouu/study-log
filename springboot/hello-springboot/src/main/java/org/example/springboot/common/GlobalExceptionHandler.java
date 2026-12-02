package org.example.springboot.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.util.LinkedHashMap;
import java.util.Map;


/**
 * 全局异常处理：把「Whitelabel Error Page」换成能看懂的 JSON。
 *
 * Whitelabel 页面出现的原因是：异常一路抛到最外层，Spring Boot 找不到 /error 的处理方法，
 * 就吐一个 500 HTML。有了这个类，任何异常都会变成 { "code": 401, "message": "..." }。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(body(e.getStatus(), e.getMessage()));
    }

    /** 访问了不存在的路径：404，不是 500。 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(body(404, "接口不存在: /" + e.getResourcePath()));
    }

    /** 请求体不是合法 JSON / 字段类型不对：这是客户端的问题，应该是 400 而不是 500。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleBadBody(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(body(400, "请求体不是合法 JSON，检查引号、逗号和字段类型"));
    }
    /** 路径对、方法不对：405，不是 500。 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(body(405, "该接口不支持 " + e.getMethod() + " 请求，只接受 " + e.getSupportedHttpMethods()));
    }

    /** Content-Type 不对：415。 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(body(415, "不支持的 Content-Type: " + e.getContentType()));
    }

    /** Accept 头要求我们生成不了：406。 */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Map<String, Object>> handleNotAcceptable(HttpMediaTypeNotAcceptableException e) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
                .body(body(406, "无法生成客户端期望的响应格式"));
    }

    /** 路径/查询参数类型转不过去（如 id 传了 abc）：400。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        String need = e.getRequiredType() == null ? "正确类型" : e.getRequiredType().getSimpleName();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(body(400, "参数 " + e.getName() + " 类型不正确，需要 " + need));
    }

    /** 少传了必填参数：400。 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(body(400, "缺少必填参数: " + e.getParameterName()));
    }

    /** 上传超过 max-file-size：413（这个异常在进 Controller 之前就抛了）。 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleTooLarge(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(body(413, "文件超过大小上限（10MB）"));
    }

    /** 兜底：打印完整堆栈到控制台，对外只给简短信息（不泄露内部细节）。 */
    /** 兜底：堆栈只进日志；对外按环境决定是否暴露详情。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        log.error("未处理的异常", e);
        String msg = isDev()
                ? e.getClass().getSimpleName() + ": " + e.getMessage()   // 本地：方便调试
                : "服务器开小差了，请稍后再试";                            // 线上：不泄露内部细节
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body(500, msg));
    }

    private final org.springframework.core.env.Environment env;

    public GlobalExceptionHandler(org.springframework.core.env.Environment env) {
        this.env = env;
    }

    private boolean isDev() {
        for (String p : env.getActiveProfiles()) {
            if ("local".equals(p)) return true;
        }
        return false;
    }

    private Map<String, Object> body(int code, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("message", message);
        return m;
    }
}
