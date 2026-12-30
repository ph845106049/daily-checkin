package com.alive.backend.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    USER_NOT_FOUND("USER_001", "User not found", HttpStatus.NOT_FOUND),
    USER_ALREADY_EXISTS("USER_002", "User already exists", HttpStatus.CONFLICT),
    INVALID_CREDENTIALS("AUTH_002", "Invalid mobile or password", HttpStatus.UNAUTHORIZED),
    ADMIN_INVALID_CREDENTIALS("ADMIN_001", "Invalid admin credentials", HttpStatus.UNAUTHORIZED),
    CHECKIN_ALREADY_DONE("CHECKIN_001", "Today has already been checked in", HttpStatus.CONFLICT),
    GUARDIAN_LIMIT_REACHED("GUARDIAN_001", "Guardian limit reached", HttpStatus.BAD_REQUEST),
    GUARDIAN_NOT_FOUND("GUARDIAN_002", "Guardian not found", HttpStatus.NOT_FOUND),
    GUARDIAN_ALREADY_EXISTS("GUARDIAN_003", "Guardian already added", HttpStatus.CONFLICT),
    GUARDIAN_SELF_BINDING("GUARDIAN_004", "You cannot be your own guardian", HttpStatus.BAD_REQUEST),
    GUARDIAN_UNBOUND("GUARDIAN_005", "Guardian is no longer bound", HttpStatus.CONFLICT),
    EVENT_NOT_FOUND("EVENT_001", "Safety event not found", HttpStatus.NOT_FOUND),
    NOTIFICATION_NOT_FOUND("NOTIFY_001", "Notification task not found", HttpStatus.NOT_FOUND),
    UNSUPPORTED_LANGUAGE("I18N_001", "Unsupported language", HttpStatus.BAD_REQUEST),
    INVALID_TIMEZONE("I18N_002", "Invalid time zone", HttpStatus.BAD_REQUEST),
    INVALID_REQUEST("COMMON_001", "Invalid request", HttpStatus.BAD_REQUEST);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }
}
