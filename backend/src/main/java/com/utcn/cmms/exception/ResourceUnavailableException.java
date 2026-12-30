package com.utcn.cmms.exception;

public class ResourceUnavailableException extends RuntimeException {

    private final String resourceType;
    private final String conflictingResource;

    public ResourceUnavailableException(String message, String resourceType, String conflictingResource) {
        super(message);
        this.resourceType = resourceType;
        this.conflictingResource = conflictingResource;
    }

    public ResourceUnavailableException(
            String message,
            String resourceType,
            String conflictingResource,
            Throwable cause
    ) {
        super(message, cause);
        this.resourceType = resourceType;
        this.conflictingResource = conflictingResource;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getConflictingResource() {
        return conflictingResource;
    }
}
