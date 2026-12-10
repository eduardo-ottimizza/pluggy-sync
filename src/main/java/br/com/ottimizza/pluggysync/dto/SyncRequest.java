package br.com.ottimizza.pluggysync.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.Setter;

/** Corpo do POST /pluggy/items/sync. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class SyncRequest {

    /** Nome exato do conector na Pluggy, ex.: "Nubank Empresas", "Santander Empresas". */
    private String connectorName;
}
