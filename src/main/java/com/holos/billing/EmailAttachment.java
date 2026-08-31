package com.holos.billing;

/** {@code contentType} is a full MIME type (e.g. {@code application/pdf}) -- passed straight
 * through to {@code MimeMessageHelper#addAttachment}, not inferred from the filename. */
public record EmailAttachment(String filename, byte[] content, String contentType) {
}
