package com.storysignal.common.exception;

import java.time.Instant;

public record ApiError(Instant timestamp, String path, int status, String message, String requestId) {
}
