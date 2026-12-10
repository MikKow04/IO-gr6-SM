package pl.put.poznan.transformer.rest.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public class SortRequest {
    private String dataType;
    private JsonNode values;
    private List<String> algorithms;
    private String order = "ascending";

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public JsonNode getValues() {
        return values;
    }

    public void setValues(JsonNode values) {
        this.values = values;
    }

    public List<String> getAlgorithms() {
        return algorithms;
    }

    public void setAlgorithms(List<String> algorithms) {
        this.algorithms = algorithms;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }
}