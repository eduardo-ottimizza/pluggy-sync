package br.com.ottimizza.pluggysync.service;

import java.net.URI;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.ottimizza.pluggysync.dto.PluggyConnector;
import br.com.ottimizza.pluggysync.dto.PluggyItem;
import br.com.ottimizza.pluggysync.dto.PluggyItemsPage;
import br.com.ottimizza.pluggysync.entity.PluggyConnection;
import br.com.ottimizza.pluggysync.repository.PluggyConnectionRepository;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Service
public class PluggyItemsSyncService {

    private static final Logger log = LoggerFactory.getLogger(PluggyItemsSyncService.class);
    private static final String ITEMS_PATH = "/v2/items";

    private final RestTemplate restTemplate;
    private final PluggyConnectionRepository repository;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public PluggyItemsSyncService(RestTemplateBuilder builder,
                                  PluggyConnectionRepository repository,
                                  ObjectMapper objectMapper,
                                  @Value("${pluggy.service.url:https://api.pluggy.ai}") String baseUrl) {
        this.restTemplate = builder.build();
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
    }

    public SyncResult sync(String connectorName, String apiKey) {
        String url = baseUrl + ITEMS_PATH;
        Set<String> visited = new HashSet<>();
        int pages = 0;
        int itemsScanned = 0;
        int itemsSaved = 0;
        int itemsSkipped = 0;

        // visited.add() impede loop caso a API devolva o mesmo cursor "next"
        while (url != null && visited.add(url)) {
            PluggyItemsPage page = fetchPage(url, apiKey);
            pages++;

            if (page.getResults() != null) {
                for (JsonNode raw : page.getResults()) {
                    itemsScanned++;
                    PluggyItem item = toItem(raw);
                    if (item == null || !matchesConnector(item, connectorName)) {
                        continue;
                    }
                    if (repository.existsById(item.getId())) {
                        itemsSkipped++;
                    } else {
                        save(item, raw);
                        itemsSaved++;
                    }
                }
            }

            url = nextUrl(page.getNext());
        }

        log.info("Sync Pluggy: {} páginas, {} itens lidos, {} salvos, {} já existiam",
                pages, itemsScanned, itemsSaved, itemsSkipped);
        return new SyncResult(pages, itemsScanned, itemsSaved, itemsSkipped);
    }

    private PluggyItemsPage fetchPage(String url, String apiKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<PluggyItemsPage> response = restTemplate.exchange(
                URI.create(url), HttpMethod.GET, new HttpEntity<Void>(headers), PluggyItemsPage.class);

        PluggyItemsPage body = response.getBody();
        return body == null ? new PluggyItemsPage() : body;
    }

    private String nextUrl(String next) {
        if (!StringUtils.hasText(next)) {
            return null;
        }
        if (next.startsWith("http")) {
            return next;
        }
        if (next.startsWith("?")) {
            return baseUrl + ITEMS_PATH + next;
        }
        return baseUrl + ITEMS_PATH + "?" + next;
    }

    private PluggyItem toItem(JsonNode raw) {
        try {
            return objectMapper.treeToValue(raw, PluggyItem.class);
        } catch (JsonProcessingException e) {
            log.warn("Item ignorado, não mapeou para PluggyItem: {}", e.getOriginalMessage());
            return null;
        }
    }

    private boolean matchesConnector(PluggyItem item, String connectorName) {
        return item.getConnector() != null && connectorName.equals(item.getConnector().getName());
    }

    private void save(PluggyItem item, JsonNode raw) {
        PluggyConnector connector = item.getConnector();
        PluggyConnection entity = new PluggyConnection();

        entity.setId(item.getId());
        entity.setConnectorId(connector.getId());
        entity.setConnectorName(connector.getName());
        entity.setExecutionStatus(item.getExecutionStatus());
        entity.setClientUserId(item.getClientUserId());
        entity.setInformation(raw.toString());
        entity.setConnectorType(connector.getType());
        entity.setStatus(item.getStatus());
        entity.setProducts(connector.getProducts() == null ? null : String.join(",", connector.getProducts()));
        entity.setPluggyCreatedAt(item.getCreatedAt());
        entity.setPluggyUpdatedAt(item.getUpdatedAt());
        entity.setSyncedAt(Instant.now());

        repository.save(entity);
    }

    @Getter
    @AllArgsConstructor
    public static class SyncResult {
        private final int pagesFetched;
        private final int itemsScanned;
        private final int itemsSaved;
        private final int itemsSkipped;
    }
}
