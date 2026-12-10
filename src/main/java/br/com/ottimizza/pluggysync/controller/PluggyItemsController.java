package br.com.ottimizza.pluggysync.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.ottimizza.pluggysync.dto.SyncRequest;
import br.com.ottimizza.pluggysync.service.PluggyConnectionQueryService;
import br.com.ottimizza.pluggysync.service.PluggyItemsSyncService;
import br.com.ottimizza.pluggysync.service.PluggyItemsSyncService.SyncResult;

@RestController
@RequestMapping("/pluggy/items")
public class PluggyItemsController {

    private final PluggyItemsSyncService syncService;
    private final PluggyConnectionQueryService queryService;

    public PluggyItemsController(PluggyItemsSyncService syncService,
                                 PluggyConnectionQueryService queryService) {
        this.syncService = syncService;
        this.queryService = queryService;
    }

    @PostMapping
    public ResponseEntity<?> sync(@RequestHeader(value = "X-API-KEY", required = false) String apiKey,
                                  @RequestBody SyncRequest request) {
        if (!StringUtils.hasText(apiKey)) {
            return ResponseEntity.badRequest().body("header X-API-KEY é obrigatório");
        }
        if (request == null || !StringUtils.hasText(request.getConnectorName())) {
            return ResponseEntity.badRequest().body("connectorName é obrigatório");
        }
        SyncResult result = syncService.sync(request.getConnectorName().trim(), apiKey.trim());
        return ResponseEntity.ok(result);
    }

    @GetMapping
    public ResponseEntity<?> findByClientUserId(@RequestParam(value = "clientUserId", required = false) String clientUserId) {
        if (!StringUtils.hasText(clientUserId)) {
            return ResponseEntity.badRequest().body("clientUserId é obrigatório");
        }
        return ResponseEntity.ok(queryService.findByClientUserId(clientUserId.trim()));
    }
}
