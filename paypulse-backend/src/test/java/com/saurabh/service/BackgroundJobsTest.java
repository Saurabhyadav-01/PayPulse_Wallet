package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.enums.*;
import com.saurabh.paypulse_backend.repository.*;
import com.saurabh.paypulse_backend.security.Secrets;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BackgroundJobsTest {
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final CheckoutService checkout = mock(CheckoutService.class);
    private final OutboxEventRepository events = mock(OutboxEventRepository.class);
    private final DeliveryService delivery = mock(DeliveryService.class);
    private final BackgroundJobs jobs = new BackgroundJobs(refunds, checkout, events, delivery);

    @Test
    void oneFailureDoesNotBlockTheNextRefund() {
        UUID first = UUID.randomUUID(), next = UUID.randomUUID();
        when(refunds.due(eq(RefundStatus.PENDING), any(), eq(Pages.of(0,20)))).thenReturn(List.of(first, next));
        doThrow(new IllegalStateException()).when(checkout).retry(first);
        jobs.refunds();
        verify(checkout).retry(first);
        verify(checkout).retry(next);
    }

    @Test
    void sendsSignedPostOnlyForTheClaimedEvent() throws Exception {
        UUID busy = UUID.randomUUID(), id = UUID.randomUUID();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var received = new AtomicReference<List<String>>();
        server.createContext("/callback", exchange -> {
            try (exchange) {
                var h = exchange.getRequestHeaders();
                received.set(List.of(exchange.getRequestMethod(), h.getFirst("X-PayPulse-Event"),
                        h.getFirst("X-PayPulse-Timestamp"), h.getFirst("X-PayPulse-Signature"),
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
                exchange.sendResponseHeaders(204, -1);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/callback";
            var job = new DeliveryService.Job(id, UUID.randomUUID(), url, "{\"amount\":25}", Secrets.random());
            when(events.due(eq(OutboxStatus.PENDING), eq(OutboxStatus.PROCESSING), any(), eq(Pages.of(0,10))))
                    .thenReturn(List.of(busy, id));
            when(delivery.claim(busy)).thenReturn(Optional.empty());
            when(delivery.claim(id)).thenReturn(Optional.of(job));
            jobs.deliver();
            verify(delivery).finish(job, 204);
            verify(delivery, times(1)).finish(any(), anyInt());
            var request = received.get();
            assertThat(request).isNotNull();
            String timestamp = request.get(2);
            String signature = Secrets.sign(job.secret(), timestamp + "." + id + "." + job.payload());
            assertThat(request).containsExactly("POST", id.toString(), timestamp, "v1=" + signature, job.payload());
        } finally {
            server.stop(0);
        }
    }
}
