package pl.put.poznan.transformer.rest.dto;

import java.util.ArrayList;
import java.util.List;

public class SortResponse {
    private List<SortResult> results;

    public SortResponse(List<SortResult> results) {
        this.results = new ArrayList<>(results);
    }

    public List<SortResult> getResults() {
        return results;
    }
}