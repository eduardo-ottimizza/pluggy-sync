package br.com.ottimizza.pluggysync.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class PluggyItem {

    private String id;
    private String status;
    private String executionStatus;
    private String clientUserId;
    private Instant createdAt;
    private Instant updatedAt;
    private PluggyConnector connector;
}
