package br.com.ottimizza.pluggysync.service;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import br.com.ottimizza.pluggysync.dto.DeleteItemsResult;
import br.com.ottimizza.pluggysync.dto.DeleteItemsResult.FailedItem;
import br.com.ottimizza.pluggysync.entity.PluggyDeleteFail;
import br.com.ottimizza.pluggysync.repository.PluggyDeleteFailRepository;

@Service
public class PluggyItemsDeleteService {

    public static final int MAX_ITEMS_PER_REQUEST = 5000;

    private static final Logger log = LoggerFactory.getLogger(PluggyItemsDeleteService.class);
    private static final String ITEMS_PATH = "/items/";
    private static final Pattern VALID_ID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
    private static final int BATCH_SIZE = 100;
    private static final int MAX_MESSAGE_LENGTH = 300;

    private final RestTemplate restTemplate;
    private final PluggyDeleteFailRepository failRepository;
    private final String baseUrl;
    private final ExecutorService executor;
    private final long batchDelayMs;
    private final long minIntervalNanos;
    private final Object rateLock = new Object();
    private long nextAllowedNanos = 0;

    public PluggyItemsDeleteService(RestTemplateBuilder builder,
                                    PluggyDeleteFailRepository failRepository,
                                    @Value("${pluggy.service.url:https://api.pluggy.ai}") String baseUrl,
                                    @Value("${pluggy.delete.concurrency:10}") int concurrency,
                                    @Value("${pluggy.delete.batch-delay-ms:1000}") long batchDelayMs,
                                    @Value("${pluggy.delete.max-requests-per-minute:200}") int maxRequestsPerMinute) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
        this.failRepository = failRepository;
        this.baseUrl = baseUrl;
        this.executor = Executors.newFixedThreadPool(Math.max(1, concurrency));
        this.batchDelayMs = Math.max(0, batchDelayMs);
        this.minIntervalNanos = TimeUnit.MINUTES.toNanos(1) / Math.max(1, maxRequestsPerMinute);
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    public DeleteItemsResult deleteItems(List<String> rawIds, String apiKey) {
        List<String> ids = normalize(rawIds);

        int deleted = 0;
        int alreadyGone = 0;
        int failed = 0;
        List<FailedItem> failures = new ArrayList<>();

        for (int from = 0; from < ids.size(); from += BATCH_SIZE) {
            List<String> batch = ids.subList(from, Math.min(from + BATCH_SIZE, ids.size()));

            List<CompletableFuture<ItemOutcome>> futures = new ArrayList<>(batch.size());
            for (String id : batch) {
                futures.add(CompletableFuture.supplyAsync(() -> deleteOne(id, apiKey), executor));
            }

            for (CompletableFuture<ItemOutcome> future : futures) {
                ItemOutcome outcome = future.join();
                if (outcome.kind == Kind.DELETED) {
                    deleted++;
                } else if (outcome.kind == Kind.ALREADY_GONE) {
                    alreadyGone++;
                } else {
                    failed++;
                    failures.add(new FailedItem(outcome.itemId, outcome.status, outcome.message));
                }
            }

            if (from + BATCH_SIZE < ids.size()) {
                pauseBetweenBatches();
            }
        }

        saveFailures(failures);

        log.info("Delete Pluggy: {} pedidos, {} apagados, {} já inexistentes, {} falhas",
                ids.size(), deleted, alreadyGone, failed);
        return new DeleteItemsResult(ids.size(), deleted, alreadyGone, failed, failures);
    }

    private ItemOutcome deleteOne(String id, String apiKey) {
        if (!VALID_ID.matcher(id).matches()) {
            return ItemOutcome.failed(id, 400, "id com formato inválido");
        }

        acquireRequestSlot();

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);

        try {
            restTemplate.exchange(URI.create(baseUrl + ITEMS_PATH + id), HttpMethod.DELETE,
                    new HttpEntity<Void>(headers), Void.class);
            return ItemOutcome.deleted(id);
        } catch (HttpStatusCodeException e) {
            int status = e.getStatusCode().value();
            if (status == 404) {
                return ItemOutcome.alreadyGone(id);
            }
            return ItemOutcome.failed(id, status, truncate(e.getResponseBodyAsString()));
        } catch (RestClientException e) {
            return ItemOutcome.failed(id, 0, truncate(e.getMessage()));
        }
    }

    private void acquireRequestSlot() {
        long waitNanos;
        synchronized (rateLock) {
            long now = System.nanoTime();
            long slot = Math.max(now, nextAllowedNanos);
            nextAllowedNanos = slot + minIntervalNanos;
            waitNanos = slot - now;
        }
        if (waitNanos > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(waitNanos);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void pauseBetweenBatches() {
        if (batchDelayMs == 0) {
            return;
        }
        try {
            Thread.sleep(batchDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void saveFailures(List<FailedItem> failures) {
        if (failures.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        List<PluggyDeleteFail> rows = new ArrayList<>(failures.size());
        for (FailedItem failure : failures) {
            PluggyDeleteFail row = new PluggyDeleteFail();
            row.setItemId(failure.getItemId());
            row.setHttpStatus(failure.getStatus());
            row.setMessage(failure.getMessage());
            row.setFailedAt(now);
            rows.add(row);
        }
        failRepository.saveAll(rows);
    }

    private List<String> normalize(List<String> rawIds) {
        Set<String> unique = new LinkedHashSet<>();
        for (String id : rawIds) {
            if (StringUtils.hasText(id)) {
                unique.add(id.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= MAX_MESSAGE_LENGTH ? text : text.substring(0, MAX_MESSAGE_LENGTH);
    }

    private enum Kind { DELETED, ALREADY_GONE, FAILED }

    private static final class ItemOutcome {

        private final Kind kind;
        private final String itemId;
        private final int status;
        private final String message;

        private ItemOutcome(Kind kind, String itemId, int status, String message) {
            this.kind = kind;
            this.itemId = itemId;
            this.status = status;
            this.message = message;
        }

        static ItemOutcome deleted(String id) {
            return new ItemOutcome(Kind.DELETED, id, 200, null);
        }

        static ItemOutcome alreadyGone(String id) {
            return new ItemOutcome(Kind.ALREADY_GONE, id, 404, null);
        }

        static ItemOutcome failed(String id, int status, String message) {
            return new ItemOutcome(Kind.FAILED, id, status, message);
        }
    }
}
