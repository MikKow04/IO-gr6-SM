package pl.put.poznan.transformer.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.springframework.stereotype.Service;
import pl.put.poznan.transformer.rest.dto.SortRequest;
import pl.put.poznan.transformer.rest.dto.SortResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class SortingService {

    private static final Set<String> SUPPORTED_ALGORITHMS = new HashSet<>(
            Arrays.asList("bubble", "insertion", "selection", "merge", "quick", "heap"));

    public List<SortResult> sort(SortRequest request) {
        if (request == null || request.getValues() == null
                || !request.getValues().isArray()) {
            throw new IllegalArgumentException("values must be a JSON array");
        }

        if (request.getValues().isEmpty()) {
            throw new IllegalArgumentException("values must not be empty");
        }

        String dataType = request.getDataType();
        String column = resolveColumn(request);
        boolean objects = request.getValues().get(0).isObject();

        for (JsonNode value : request.getValues()) {
            if (value.isObject() != objects) {
                throw new IllegalArgumentException(
                        "values must contain only objects or only scalar values");
            }
        }

        if (objects) {
            if (column == null || column.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "column name must be provided for object values");
            }
            column = column.trim();
            dataType = validateObjectValues(request.getValues(), column, dataType);
        } else {
            validateScalarValues(request.getValues(), dataType);
        }

        Comparator<JsonNode> comparator =
                createComparator(dataType, objects ? column : null);

        String order = request.getOrder();
        if ("descending".equalsIgnoreCase(order)) {
            comparator = comparator.reversed();
        } else if (!"ascending".equalsIgnoreCase(order)) {
            throw new IllegalArgumentException(
                    "order must be ascending or descending");
        }

        if (request.getAlgorithms() == null || request.getAlgorithms().isEmpty()) {
            throw new IllegalArgumentException(
                    "select at least one sorting algorithm");
        }
        if (request.getAlgorithms().size() > SUPPORTED_ALGORITHMS.size()) {
            throw new IllegalArgumentException(
                    "select no more than 6 sorting algorithms");
        }

        List<String> algorithms = new ArrayList<>();
        Set<String> selectedAlgorithms = new HashSet<>();
        for (String algorithm : request.getAlgorithms()) {
            if (algorithm == null || algorithm.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "algorithm names must not be empty");
            }

            String normalizedAlgorithm = algorithm.trim().toLowerCase(Locale.ROOT);
            if (!SUPPORTED_ALGORITHMS.contains(normalizedAlgorithm)) {
                throw new IllegalArgumentException(
                        "Unsupported algorithm: " + algorithm);
            }

            if (!selectedAlgorithms.add(normalizedAlgorithm)) {
                throw new IllegalArgumentException(
                        "An algorithm may only be selected once: "
                                + normalizedAlgorithm);
            }

            algorithms.add(normalizedAlgorithm);
        }

        List<SortResult> results = new ArrayList<>();
        for (String algorithm : algorithms) {
            List<JsonNode> values = new ArrayList<>();
            request.getValues().forEach(values::add);

            long start = System.nanoTime();
            sortValues(values, algorithm, comparator);
            double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;

            ArrayNode sortedValues = JsonNodeFactory.instance.arrayNode();
            values.forEach(sortedValues::add);
            results.add(new SortResult(algorithm, elapsedMs, sortedValues));
        }

        return results;
    }

    private String resolveColumn(SortRequest request) {
        String[] candidates = {
                request.getColumn(),
                request.getProperty(),
                request.getColumnName(),
                request.getPropertyName(),
                request.getSortBy()
        };

        for (String candidate : candidates) {
            if (candidate != null && !candidate.trim().isEmpty()) {
                return candidate.trim();
            }
        }

        if (request.getColumns() != null && request.getColumns().size() == 1) {
            return request.getColumns().get(0);
        }
        if (request.getColumns() != null && request.getColumns().size() > 1) {
            throw new IllegalArgumentException(
                    "exactly one column name must be provided");
        }
        return null;
    }

    private String validateObjectValues(
            JsonNode values,
            String column,
            String requestedDataType) {
        String detectedDataType = null;

        for (JsonNode value : values) {
            if (!value.isObject() || !value.has(column)
                    || value.get(column).isNull()) {
                throw new IllegalArgumentException(
                        "invalid column name: " + column);
            }

            JsonNode propertyValue = value.get(column);
            String propertyDataType = propertyValue.isIntegralNumber()
                    ? "integer"
                    : propertyValue.isTextual() ? "text" : null;

            if (propertyDataType == null) {
                throw new IllegalArgumentException(
                        "column values must be integers or text");
            }
            if (detectedDataType == null) {
                detectedDataType = propertyDataType;
            } else if (!detectedDataType.equals(propertyDataType)) {
                throw new IllegalArgumentException(
                        "column values must have a consistent dataType");
            }
        }

        if (requestedDataType != null
                && !requestedDataType.isBlank()
                && !requestedDataType.equalsIgnoreCase(detectedDataType)) {
            throw new IllegalArgumentException(
                    "values must match dataType");
        }
        return detectedDataType;
    }

    private void validateScalarValues(
            JsonNode values,
            String dataType) {
        if (!"integer".equalsIgnoreCase(dataType)
                && !"text".equalsIgnoreCase(dataType)) {
            throw new IllegalArgumentException(
                    "dataType must be integer or text");
        }

        for (JsonNode value : values) {
            boolean valid = "integer".equalsIgnoreCase(dataType)
                    ? value.isIntegralNumber()
                    : value.isTextual();

            if (!valid) {
                throw new IllegalArgumentException(
                        "values must match dataType");
            }
        }
    }

    private void sortValues(
            List<JsonNode> values,
            String algorithm,
            Comparator<JsonNode> comparator) {
        switch (algorithm) {
            case "bubble":
                bubbleSort(values, comparator);
                break;
            case "insertion":
                insertionSort(values, comparator);
                break;
            case "selection":
                selectionSort(values, comparator);
                break;
            case "merge":
                mergeSort(values, comparator);
                break;
            case "quick":
                quickSort(values, 0, values.size() - 1, comparator);
                break;
            case "heap":
                heapSort(values, comparator);
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported algorithm: " + algorithm);
        }
    }

    private Comparator<JsonNode> createComparator(
            String dataType,
            String column) {
        boolean objectValues = column != null;

        if ("integer".equalsIgnoreCase(dataType)) {
            return (left, right) ->
                    objectValues
                            ? left.get(column).bigIntegerValue()
                                    .compareTo(right.get(column).bigIntegerValue())
                            : left.bigIntegerValue()
                                    .compareTo(right.bigIntegerValue());
        }

        if ("text".equalsIgnoreCase(dataType)) {
            return (left, right) ->
                    objectValues
                            ? left.get(column).textValue()
                                    .compareTo(right.get(column).textValue())
                            : left.textValue().compareTo(right.textValue());
        }

        throw new IllegalArgumentException(
                "dataType must be integer or text");
    }

    private void bubbleSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator) {
        for (int end = values.size() - 1; end > 0; end--) {
            for (int i = 0; i < end; i++) {
                if (comparator.compare(values.get(i), values.get(i + 1)) > 0) {
                    swap(values, i, i + 1);
                }
            }
        }
    }

    private void insertionSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator) {
        for (int i = 1; i < values.size(); i++) {
            JsonNode current = values.get(i);
            int position = i - 1;

            while (position >= 0
                    && comparator.compare(values.get(position), current) > 0) {
                values.set(position + 1, values.get(position));
                position--;
            }

            values.set(position + 1, current);
        }
    }

    private void selectionSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator) {
        for (int i = 0; i < values.size() - 1; i++) {
            int smallest = i;

            for (int j = i + 1; j < values.size(); j++) {
                if (comparator.compare(values.get(j), values.get(smallest)) < 0) {
                    smallest = j;
                }
            }

            swap(values, i, smallest);
        }
    }

    private void mergeSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator) {
        if (values.size() < 2) {
            return;
        }

        int middle = values.size() / 2;
        List<JsonNode> left = new ArrayList<>(values.subList(0, middle));
        List<JsonNode> right = new ArrayList<>(
                values.subList(middle, values.size()));

        mergeSort(left, comparator);
        mergeSort(right, comparator);

        int leftIndex = 0;
        int rightIndex = 0;
        int outputIndex = 0;

        while (leftIndex < left.size() && rightIndex < right.size()) {
            if (comparator.compare(
                    left.get(leftIndex), right.get(rightIndex)) <= 0) {
                values.set(outputIndex++, left.get(leftIndex++));
            } else {
                values.set(outputIndex++, right.get(rightIndex++));
            }
        }

        while (leftIndex < left.size()) {
            values.set(outputIndex++, left.get(leftIndex++));
        }

        while (rightIndex < right.size()) {
            values.set(outputIndex++, right.get(rightIndex++));
        }
    }

    private void quickSort(
            List<JsonNode> values,
            int low,
            int high,
            Comparator<JsonNode> comparator) {
        if (low >= high) {
            return;
        }

        int left = low;
        int right = high;
        JsonNode pivot = values.get(low + (high - low) / 2);

        while (left <= right) {
            while (comparator.compare(values.get(left), pivot) < 0) {
                left++;
            }

            while (comparator.compare(values.get(right), pivot) > 0) {
                right--;
            }

            if (left <= right) {
                swap(values, left, right);
                left++;
                right--;
            }
        }

        if (low < right) {
            quickSort(values, low, right, comparator);
        }

        if (left < high) {
            quickSort(values, left, high, comparator);
        }
    }

    private void heapSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator) {
        int size = values.size();

        for (int root = size / 2 - 1; root >= 0; root--) {
            heapify(values, size, root, comparator);
        }

        for (int end = size - 1; end > 0; end--) {
            swap(values, 0, end);
            heapify(values, end, 0, comparator);
        }
    }

    private void heapify(
            List<JsonNode> values,
            int size,
            int root,
            Comparator<JsonNode> comparator) {
        int largest = root;
        int left = 2 * root + 1;
        int right = 2 * root + 2;

        if (left < size
                && comparator.compare(values.get(left), values.get(largest)) > 0) {
            largest = left;
        }

        if (right < size
                && comparator.compare(values.get(right), values.get(largest)) > 0) {
            largest = right;
        }

        if (largest != root) {
            swap(values, root, largest);
            heapify(values, size, largest, comparator);
        }
    }

    private void swap(List<JsonNode> values, int first, int second) {
        JsonNode temporary = values.get(first);
        values.set(first, values.get(second));
        values.set(second, temporary);
    }
}