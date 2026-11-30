package org.daivu.blogsystem.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    // ----- Common -----
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Validation failed. Please check the request data."),
    INVALID_SORT_FIELD(HttpStatus.BAD_REQUEST, "Sorting by the requested field is not supported."),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "The 'createdFrom' date must not be after 'createdTo'."),
    DATA_CONFLICT(HttpStatus.CONFLICT, "The request conflicts with the current state of the resource."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later."),

    // ----- Authentication / authorization -----
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Authentication is required, or the access token is invalid or expired."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid username or password."),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "Your account has been disabled. Please contact the administrator."),
    TOO_MANY_LOGIN_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many failed login attempts. Please try again later."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "You do not have permission to perform this action."),
    NOT_RESOURCE_OWNER(HttpStatus.FORBIDDEN, "Only the owner of this resource can perform this action."),

    // ----- User -----
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "User not found."),
    USERNAME_EXISTED(HttpStatus.CONFLICT, "Username is already taken."),
    EMAIL_EXISTED(HttpStatus.CONFLICT, "Email is already registered."),
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "The current password is incorrect."),
    SELF_ACTION_FORBIDDEN(HttpStatus.FORBIDDEN, "You cannot disable or delete your own account."),

    // ----- Post -----
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "Post not found."),
    POST_TITLE_EXISTED(HttpStatus.CONFLICT, "A post with this title already exists."),

    // ----- Attachment / file storage -----
    ATTACHMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Attachment not found."),
    ATTACHMENT_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "A post can have at most 10 attachments."),
    INVALID_FILE(HttpStatus.BAD_REQUEST, "The uploaded file is missing, empty or has an invalid name."),
    UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "This file type is not supported."),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "The uploaded file exceeds the maximum allowed size."),
    FILE_STORAGE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "The file could not be stored or read. Please try again later.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
