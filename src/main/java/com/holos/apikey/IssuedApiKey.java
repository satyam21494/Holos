package com.holos.apikey;

/** The one-time response to a key issuance: the real plaintext value, plus the same masked record every later read returns. */
public record IssuedApiKey(String apiKey, ApiKeyResponse metadata) {
}
