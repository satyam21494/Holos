package com.holos.postcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.tools.custom.WebhookInvocationException;
import com.holos.tools.custom.WebhookToolInvoker;
import com.holos.tools.custom.WebhookToolResult;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

/** Same structure as {@code KafkaOutboxRelayTest} — the identical retry-bookkeeping shape, a different transport. */
class PostCallAnalysisDeliveryRelayTest {

    @Test
    void deliversPendingResultsAndMarksDelivered() {
        PostCallAnalysisDeliveryRepository repository = mock(PostCallAnalysisDeliveryRepository.class);
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        PostCallAnalysisDeliveryProperties properties = new PostCallAnalysisDeliveryProperties();
        PostCallAnalysisDelivery delivery = new PostCallAnalysisDelivery(
                "pcar_1", "acme-bank", "https://example.com/hook", "{\"resultId\":\"pcar_1\"}");

        when(repository.lockBatchByStatus(eq(PostCallAnalysisDeliveryStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(delivery));
        when(invoker.invoke("https://example.com/hook", "{\"resultId\":\"pcar_1\"}", properties.getDeliveryTimeout()))
                .thenReturn(new WebhookToolResult(200, "ok"));

        new PostCallAnalysisDeliveryRelay(repository, invoker, properties).deliverPendingResults();

        assertThat(delivery.getStatus()).isEqualTo(PostCallAnalysisDeliveryStatus.DELIVERED);
        assertThat(delivery.getDeliveredAt()).isNotNull();
        verify(repository).save(delivery);
    }

    @Test
    void marksDeliveryFailedAfterMaxAttemptsWhenTheInvokerThrows() {
        PostCallAnalysisDeliveryRepository repository = mock(PostCallAnalysisDeliveryRepository.class);
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        PostCallAnalysisDeliveryProperties properties = new PostCallAnalysisDeliveryProperties();
        properties.setMaxAttempts(1);
        PostCallAnalysisDelivery delivery = new PostCallAnalysisDelivery(
                "pcar_1", "acme-bank", "https://example.com/hook", "{}");

        when(repository.lockBatchByStatus(eq(PostCallAnalysisDeliveryStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(delivery));
        when(invoker.invoke(eq("https://example.com/hook"), eq("{}"), any(Duration.class)))
                .thenThrow(new WebhookInvocationException("endpoint unreachable"));

        new PostCallAnalysisDeliveryRelay(repository, invoker, properties).deliverPendingResults();

        assertThat(delivery.getStatus()).isEqualTo(PostCallAnalysisDeliveryStatus.FAILED);
        assertThat(delivery.getAttempts()).isEqualTo(1);
        assertThat(delivery.getLastError()).contains("endpoint unreachable");
        verify(repository).save(delivery);
    }

    @Test
    void aNonSuccessfulStatusCodeIsTreatedAsAFailureNotADelivery() {
        PostCallAnalysisDeliveryRepository repository = mock(PostCallAnalysisDeliveryRepository.class);
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        PostCallAnalysisDeliveryProperties properties = new PostCallAnalysisDeliveryProperties();
        PostCallAnalysisDelivery delivery = new PostCallAnalysisDelivery(
                "pcar_1", "acme-bank", "https://example.com/hook", "{}");

        when(repository.lockBatchByStatus(eq(PostCallAnalysisDeliveryStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(delivery));
        when(invoker.invoke(eq("https://example.com/hook"), eq("{}"), any(Duration.class)))
                .thenReturn(new WebhookToolResult(500, "server error"));

        new PostCallAnalysisDeliveryRelay(repository, invoker, properties).deliverPendingResults();

        assertThat(delivery.getStatus()).isNotEqualTo(PostCallAnalysisDeliveryStatus.DELIVERED);
        assertThat(delivery.getLastError()).contains("500");
    }

    @Test
    void staysPendingForRetryWhenAttemptsHaveNotYetReachedTheMax() {
        PostCallAnalysisDeliveryRepository repository = mock(PostCallAnalysisDeliveryRepository.class);
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        PostCallAnalysisDeliveryProperties properties = new PostCallAnalysisDeliveryProperties();
        properties.setMaxAttempts(3);
        PostCallAnalysisDelivery delivery = new PostCallAnalysisDelivery(
                "pcar_1", "acme-bank", "https://example.com/hook", "{}");

        when(repository.lockBatchByStatus(eq(PostCallAnalysisDeliveryStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(delivery));
        when(invoker.invoke(eq("https://example.com/hook"), eq("{}"), any(Duration.class)))
                .thenThrow(new WebhookInvocationException("timeout"));

        new PostCallAnalysisDeliveryRelay(repository, invoker, properties).deliverPendingResults();

        assertThat(delivery.getStatus()).isEqualTo(PostCallAnalysisDeliveryStatus.PENDING);
        assertThat(delivery.getAttempts()).isEqualTo(1);
    }
}
