package com.marketplace.exceptions;

import com.marketplace.dtos.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Bộ xử lý lỗi tập trung duy nhất của toàn hệ thống.
 * Chịu trách nhiệm ánh xạ errorCode từ AppException sang HTTP Status tương ứng và đóng gói vào ApiResponse.
 */
@RestControllerAdvice
@SuppressWarnings("null")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex, HttpServletRequest request) {
        HttpStatus status = mapErrorCodeToHttpStatus(ex.getErrorCode());
        ApiResponse<Void> body = ApiResponse.error(
                status.value(),
                status.getReasonPhrase(),
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI()
        );
        if (ex instanceof GeminiException geminiError) {
            log.warn("Gemini request failed [requestId={}, code={}, model={}, diagnostic={}]",
                    body.getRequestId(), ex.getErrorCode(), geminiError.getModel(), geminiError.getDiagnostic());
        }
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        List<ApiResponse.FieldValidationError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> ApiResponse.FieldValidationError.builder()
                        .field(err.getField())
                        .message(err.getDefaultMessage())
                        .build())
                .collect(Collectors.toList());

        String firstErrorMessage = fieldErrors.isEmpty()
                ? "Dữ liệu đầu vào không hợp lệ"
                : fieldErrors.get(0).getMessage();

        HttpStatus status = HttpStatus.BAD_REQUEST;
        ApiResponse<Void> body = ApiResponse.validationError(
                status.value(),
                status.getReasonPhrase(),
                firstErrorMessage,
                request.getRequestURI(),
                fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadableException(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ApiResponse<Void> body = ApiResponse.error(
                status.value(),
                status.getReasonPhrase(),
                "BAD_REQUEST",
                "Định dạng dữ liệu JSON gửi lên không hợp lệ",
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(
            Exception ex,
            HttpServletRequest request) {
        HttpStatus status = HttpStatus.FORBIDDEN;
        ApiResponse<Void> body = ApiResponse.error(
                status.value(),
                status.getReasonPhrase(),
                "FORBIDDEN_RESOURCE",
                "Bạn không có quyền truy cập chức năng này",
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request) {
        log.error("Unhandled exception [path={}]: {}", request.getRequestURI(), ex.getMessage(), ex);
        // Không trả về stack trace hay thông tin nhạy cảm của CSDL ra ngoài Client
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        ApiResponse<Void> body = ApiResponse.error(
                status.value(),
                status.getReasonPhrase(),
                "INTERNAL_SERVER_ERROR",
                "Đã xảy ra lỗi hệ thống ngoài ý muốn, vui lòng thử lại sau",
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadSize(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {
        if (isApplicationSubmission(request)) {
            return handleAppException(new AppException("CV_FILE_TOO_LARGE", "Tệp PDF không được vượt quá 5 MiB"),
                    request);
        }
        if (!isCvExtraction(request)) {
            return handleUnexpectedException(ex, request);
        }
        return handleAppException(new AppException("AI_CV_TOO_LARGE", "Tệp PDF không được vượt quá 5 MiB"),
                request);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMultipart(MultipartException ex, HttpServletRequest request) {
        if (!isCvExtraction(request) && !isApplicationSubmission(request)) {
            return handleUnexpectedException(ex, request);
        }
        return handleAppException(new AppException("BAD_REQUEST", "Dữ liệu tệp tải lên không hợp lệ"), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaType(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        if (isCvExtraction(request)) {
            return handleAppException(new AppException("AI_CV_UNSUPPORTED_FORMAT",
                    "Yêu cầu tải CV phải dùng multipart/form-data"), request);
        }
        if (isApplicationSubmission(request)) {
            return handleAppException(new AppException("CV_FILE_UNSUPPORTED",
                    "Yêu cầu ứng tuyển phải dùng JSON hoặc multipart/form-data"), request);
        }
        return handleUnexpectedException(ex, request);
    }

    private boolean isCvExtraction(HttpServletRequest request) {
        return request.getRequestURI().equals(request.getContextPath() + "/api/v1/ai/cv/extract");
    }

    private boolean isApplicationSubmission(HttpServletRequest request) {
        return "POST".equals(request.getMethod())
                && request.getRequestURI().substring(request.getContextPath().length())
                        .matches("/api/v1/jobs/[^/]+/applications");
    }

    private HttpStatus mapErrorCodeToHttpStatus(String errorCode) {
        if (errorCode == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return switch (errorCode) {
            case "CV_FILE_EMPTY" -> HttpStatus.BAD_REQUEST;
            case "CV_FILE_TOO_LARGE" -> HttpStatus.PAYLOAD_TOO_LARGE;
            case "CV_FILE_UNSUPPORTED" -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case "CV_FILE_INVALID", "CV_FILE_ENCRYPTED" -> HttpStatus.UNPROCESSABLE_ENTITY;
            case "CV_FILE_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "AI_CONSENT_REQUIRED", "AI_CV_EMPTY_FILE" -> HttpStatus.BAD_REQUEST;
            case "AI_CV_TOO_LARGE" -> HttpStatus.PAYLOAD_TOO_LARGE;
            case "AI_CV_UNSUPPORTED_FORMAT" -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case "AI_CV_INVALID_PDF", "AI_CV_ENCRYPTED", "AI_CV_TEXT_LIMIT", "AI_CV_NO_TEXT" ->
                    HttpStatus.UNPROCESSABLE_ENTITY;
            case "AI_UPSTREAM_ERROR", "AI_INVALID_RESPONSE" -> HttpStatus.BAD_GATEWAY;
            case "AI_UNAVAILABLE", "AI_QUOTA_EXCEEDED" -> HttpStatus.SERVICE_UNAVAILABLE;
            case "AI_TIMEOUT" -> HttpStatus.GATEWAY_TIMEOUT;
            case "BAD_REQUEST", "INVALID_ROLE", "VALIDATION_ERROR" -> HttpStatus.BAD_REQUEST;
            case "UNAUTHORIZED_ACCESS", "INVALID_CREDENTIALS", "TOKEN_EXPIRED", "INVALID_TOKEN" -> HttpStatus.UNAUTHORIZED;
            case "FORBIDDEN_RESOURCE", "ACCOUNT_LOCKED", "REVIEW_NOT_ALLOWED" -> HttpStatus.FORBIDDEN;
            case "USER_NOT_FOUND", "PROFILE_NOT_FOUND", "JOB_NOT_FOUND", "APPLICATION_NOT_FOUND", "LOCATION_NOT_FOUND", "CATEGORY_NOT_FOUND", "NOTIFICATION_NOT_FOUND", "REVIEW_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "EMAIL_ALREADY_EXISTS", "APPLICATION_CONFLICT", "INVALID_STATUS_TRANSITION", "JOB_NOT_OPEN", "CV_REQUIRED", "SLOTS_EXCEEDED", "JOB_NOT_COMPLETED", "REVIEW_CONFLICT", "RESOURCE_IN_USE", "DUPLICATE_RESOURCE", "ADMIN_SELF_LOCK" -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
