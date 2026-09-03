package com.holos.tools.custom;

import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/** Keeps response consumption under HttpRequest's timeout without buffering arbitrary upstream data. */
final class BoundedWebhookBodySubscriber implements HttpResponse.BodySubscriber<String> {
    private final java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
    private final CompletableFuture<String> body = new CompletableFuture<>();
    private Flow.Subscription subscription;
    @Override public CompletionStage<String> getBody() { return body; }
    @Override public void onSubscribe(Flow.Subscription subscription) {
        this.subscription = subscription; subscription.request(1);
    }
    @Override public void onNext(List<ByteBuffer> items) {
        for (ByteBuffer buffer : items) {
            if (bytes.size() + buffer.remaining() > 65536) {
                subscription.cancel(); body.completeExceptionally(new java.io.IOException("Response size limit exceeded.")); return;
            }
            byte[] part = new byte[buffer.remaining()]; buffer.get(part); bytes.writeBytes(part);
        }
        subscription.request(1);
    }
    @Override public void onError(Throwable error) { body.completeExceptionally(error); }
    @Override public void onComplete() { body.complete(bytes.toString(StandardCharsets.UTF_8)); }
}
