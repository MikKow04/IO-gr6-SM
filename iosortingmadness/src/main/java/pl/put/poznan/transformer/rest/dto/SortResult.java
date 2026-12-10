package pl.put.poznan.transformer.rest.dto;

import com.fasterxml.jackson.databind.JsonNode;

public class SortResult {
    private String algorithm;
    private double executionTimeMs;
    private JsonNode sortedValues;

    public SortResult(String algorithm, double executionTimeMs, JsonNode sortedValues) {
        this.algorithm = algorithm;
        this.executionTimeMs = executionTimeMs;
        this.sortedValues = sortedValues;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public double getExecutionTimeMs() {
        return executionTimeMs;
    }

    public JsonNode getSortedValues() {
        return sortedValues;
    }
}
