package br.com.ottimizza.pluggysync.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class PluggyConnector {

    private Integer id;
    private String name;
    private String type;
    private String country;
    private List<String> products;
}
