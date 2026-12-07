package com.sumpositive.common.exception;

import com.sumpositive.common.enums.PermissionScope;
import lombok.Getter;

@Getter
public class AccessDeniedOperationException extends RuntimeException {

    private final PermissionScope scope;
    private final String requiredPermission;

    public AccessDeniedOperationException(String message) {
        super(message);
        this.scope = null;
        this.requiredPermission = null;
    }

    public AccessDeniedOperationException(String message, PermissionScope scope, String requiredPermission) {
        super(message);
        this.scope = scope;
        this.requiredPermission = requiredPermission;
    }
}