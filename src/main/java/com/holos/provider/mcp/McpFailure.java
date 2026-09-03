package com.holos.provider.mcp;

/** Codes are deliberately static: remote error bodies and network exceptions may contain secrets. */
final class McpFailure extends RuntimeException {
    McpFailure(String code) { super(code); }
}
