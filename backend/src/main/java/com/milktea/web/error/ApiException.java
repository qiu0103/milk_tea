package com.milktea.web.error;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    /** 创建 ApiException 实例。 */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** 获取状态。 */
    public HttpStatus getStatus() {
        return status;
    }

    /** 获取code。 */
    public String getCode() {
        return code;
    }

    /** 处理APIexception的 notFound 逻辑。 */
    public static ApiException notFound(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    /** 处理APIexception的 forbidden 逻辑。 */
    public static ApiException forbidden(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    /** 处理APIexception的 conflict 逻辑。 */
    public static ApiException conflict(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.CONFLICT, "CONFLICT", message);
    }

    /** 处理APIexception的 badRequest 逻辑。 */
    public static ApiException badRequest(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }

    /** 语义错误（分店未营业等），与 SRS 422 对齐。 */
    public static ApiException unprocessable(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "UNPROCESSABLE_ENTITY", message);
    }

    /** 处理APIexception的 insufficientInventory 逻辑。 */
    public static ApiException insufficientInventory(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_INVENTORY", message);
    }

    /** 积分原子更新影响行数异常（如用户行缺失）；返回统一 JSON，便于客户端展示。 */
    public static ApiException pointsUpdateFailed(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "POINTS_UPDATE_FAILED", message);
    }

    /** 处理APIexception的 serviceUnavailable 逻辑。 */
    public static ApiException serviceUnavailable(String message) {
        /** 处理APIexception的 ApiException 逻辑。 */
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", message);
    }
}
