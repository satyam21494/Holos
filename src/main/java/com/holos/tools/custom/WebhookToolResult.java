package com.holos.tools.custom;

public record WebhookToolResult(int statusCode, String body) {

    public boolean successful() {
        return statusCode >= 200 && statusCode < 300;
    }
}
