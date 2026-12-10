package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.common.error.*;

@Component
class TicketAiBudget {
    private final Semaphore slots;
    private final int perMinute;
    private final Map<UUID, ArrayDeque<Long>> requests = new HashMap<>();

    TicketAiBudget(@Value("${app.ai.concurrency:4}") int concurrency,
                   @Value("${app.ai.requests-per-minute:5}") int perMinute) {
        if (concurrency < 1 || perMinute < 1) throw new IllegalArgumentException("Invalid ticket AI limits");
        this.slots = new Semaphore(concurrency);
        this.perMinute = perMinute;
    }

    <T> T call(UUID userId, Supplier<T> provider) {
        if (!slots.tryAcquire()) throw busy();
        try {
            countRequest(userId);
            return provider.get();
        } finally {
            slots.release();
        }
    }

    private synchronized void countRequest(UUID userId) {
        long now = System.nanoTime();
        long window = Duration.ofMinutes(1).toNanos();
        requests.values().removeIf(times -> {
            while (!times.isEmpty() && now - times.peekFirst() >= window) times.removeFirst();
            return times.isEmpty();
        });
        var times = requests.computeIfAbsent(userId, unused -> new ArrayDeque<>());
        if (times.size() >= perMinute) throw busy();
        times.addLast(now);
    }

    private static AppException busy() {
        return new AppException(ErrorCode.AI_RATE_LIMITED, "Trợ lý AI đang bận. Vui lòng thử lại sau.", HttpStatus.TOO_MANY_REQUESTS);
    }
}
