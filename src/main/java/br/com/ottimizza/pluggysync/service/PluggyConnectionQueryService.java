package br.com.ottimizza.pluggysync.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.ottimizza.pluggysync.dto.PluggyConnectionView;
import br.com.ottimizza.pluggysync.entity.PluggyConnection;
import br.com.ottimizza.pluggysync.repository.PluggyConnectionRepository;

@Service
public class PluggyConnectionQueryService {

    private final PluggyConnectionRepository repository;
    private final ObjectMapper objectMapper;

    public PluggyConnectionQueryService(PluggyConnectionRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public List<PluggyConnectionView> findByClientUserId(String clientUserId) {
        List<PluggyConnectionView> result = new ArrayList<>();
        for (PluggyConnection entity : repository.findByClientUserId(clientUserId)) {
            result.add(toView(entity));
        }
        return result;
    }

    private PluggyConnectionView toView(PluggyConnection entity) {
        PluggyConnectionView view = new PluggyConnectionView();
        view.setId(entity.getId());
        view.setConnectorId(entity.getConnectorId());
        view.setConnectorName(entity.getConnectorName());
        view.setExecutionStatus(entity.getExecutionStatus());
        view.setConnectorType(entity.getConnectorType());
        view.setClientUserId(entity.getClientUserId());
        view.setStatus(entity.getStatus());
        view.setProducts(entity.getProducts());
        view.setPluggyCreatedAt(entity.getPluggyCreatedAt());
        view.setPluggyUpdatedAt(entity.getPluggyUpdatedAt());
        view.setSyncedAt(entity.getSyncedAt());
        view.setInformation(parse(entity.getInformation()));
        return view;
    }

    private JsonNode parse(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
