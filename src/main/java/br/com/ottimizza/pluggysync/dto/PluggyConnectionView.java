package br.com.ottimizza.pluggysync.dto;

import java.time.Instant;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.Getter;
import lombok.Setter;

/** Conexão retornada pela API de consulta. */
@Getter
@Setter
public class PluggyConnectionView {

    private String id;
    private Integer connectorId;
    private String connectorName;
    private String executionStatus;
    private String connectorType;
    private String clientUserId;
    private String status;
    private String products;
    private Instant pluggyCreatedAt;
    private Instant pluggyUpdatedAt;
    private Instant syncedAt;
    private JsonNode information;
}
