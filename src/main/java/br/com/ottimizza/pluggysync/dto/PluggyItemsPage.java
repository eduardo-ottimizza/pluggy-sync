package br.com.ottimizza.pluggysync.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class PluggyItemsPage {

    private List<JsonNode> results;
    private Integer total;
    private Integer totalPages;
    private Integer page;

    /** Cursor da próxima página, ex.: "?after=MjAy...%3D%3D". Nulo quando acabou. */
    private String next;
}
