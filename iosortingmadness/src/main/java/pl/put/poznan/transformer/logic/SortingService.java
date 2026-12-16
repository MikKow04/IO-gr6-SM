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

/**
 * Validates sorting requests and applies the requested sorting algorithms.
 *
 * <p>Scalar values and object properties can be sorted as integers or text.
 * Object values are compared using one selected property. Supported algorithms
 * are bubble, insertion, selection, merge, quick, and heap sort. A positive
 * iteration limit can stop each algorithm after its defined unit of work;
 * non-positive limits allow the algorithm to finish.</p>
 *
 * <p>Each selected algorithm sorts its own copy of the input values, so
 * results are independent and are returned in the order in which the
 * algorithms were requested.</p>
 */
@Service
public class SortingService {

    /**
     * Algorithm names accepted by this service after trimming and
     * case-insensitive normalization.
     */
    private static final Set<String> SUPPORTED_ALGORITHMS = new HashSet<>(
            Arrays.asList("bubble", "insertion", "selection", "merge", "quick", "heap"));

    /**
     * Validates a sorting request, sorts its values with each selected
     * algorithm, and measures each algorithm's execution time.
     *
     * <p>Values must be a non-empty JSON array containing either scalar
     * integers/text or objects. Object values require one property name,
     * provided through one of the supported column aliases. Scalar values
     * require a {@code dataType}; for object values the type is inferred from
     * the selected property and, if supplied, must match {@code dataType}.
     * The order must be {@code ascending} or {@code descending}.</p>
     *
     * <p>Each algorithm receives a separate copy of the input. If
     * {@code iterationLimit} is positive, it limits completed iterations
     * separately for each algorithm and a result may therefore be partially
     * sorted. A non-positive limit does not impose a limit.</p>
     *
     * @param request request containing values, type, order, algorithms, and
     *                optional object-property and iteration-limit settings
     * @return one result per selected algorithm, in request order, including
     *         sorted values and measured execution time in milliseconds
     * @throws IllegalArgumentException if the request, its values, selected
     *                                  algorithms, order, or object property
     *                                  are invalid
     */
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
            sortValues(values, algorithm, comparator, request.getIterationLimit());
            double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;

            ArrayNode sortedValues = JsonNodeFactory.instance.arrayNode();
            values.forEach(sortedValues::add);
            results.add(new SortResult(algorithm, elapsedMs, sortedValues));
        }

        return results;
    }

    /**
     * Finds the object property to sort by, accepting the request's supported
     * property aliases.
     *
     * <p>The first non-blank alias takes precedence. If none is provided, a
     * single entry in {@code columns} is accepted. Multiple entries in
     * {@code columns} are rejected because this service sorts by one property
     * only.</p>
     *
     * @param request request containing the property aliases and columns list
     * @return the trimmed property name, or {@code null} if none was supplied
     * @throws IllegalArgumentException if more than one column is supplied
     *                                  without a property alias
     */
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

    /**
     * Validates the selected property on every object and detects its value
     * type.
     *
     * @param values JSON array whose elements must be objects
     * @param column property name used for comparison
     * @param requestedDataType optional type supplied by the request
     * @return detected property type: {@code integer} or {@code text}
     * @throws IllegalArgumentException if the property is missing or null, its
     *                                  values are not integers or text, values
     *                                  have mixed types, or the requested type
     *                                  does not match the detected type
     */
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

    /**
     * Ensures every scalar value matches the requested data type.
     *
     * @param values JSON array of scalar values
     * @param dataType required type, either {@code integer} or {@code text}
     * @throws IllegalArgumentException if the type is unsupported or any value
     *                                  does not match it
     */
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

    /**
     * Dispatches sorting to the implementation matching the normalized
     * algorithm name.
     *
     * @param values mutable list of values to sort
     * @param algorithm normalized supported algorithm name
     * @param comparator comparator defining the requested value ordering
     * @param iterationLimit maximum number of completed iterations, or a
     *                       non-positive value for no limit
     * @throws IllegalArgumentException if the algorithm name is unsupported
     */
    private void sortValues(
            List<JsonNode> values,
            String algorithm,
            Comparator<JsonNode> comparator,
            int iterationLimit) {
        IterationLimit limit = new IterationLimit(iterationLimit);
        switch (algorithm) {
            case "bubble":
                bubbleSort(values, comparator, limit);
                break;
            case "insertion":
                insertionSort(values, comparator, limit);
                break;
            case "selection":
                selectionSort(values, comparator, limit);
                break;
            case "merge":
                mergeSort(values, comparator, limit);
                break;
            case "quick":
                quickSort(values, 0, values.size() - 1, comparator, limit);
                break;
            case "heap":
                heapSort(values, comparator, limit);
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported algorithm: " + algorithm);
        }
    }

    /**
     * Creates a comparator for scalar values or for one property of object
     * values.
     *
     * <p>Integers are compared numerically and text values lexicographically
     * using Java's {@link String#compareTo(String)} ordering.</p>
     *
     * @param dataType value type, either {@code integer} or {@code text}
     * @param column property name for object values, or {@code null} for
     *               scalar values
     * @return comparator for the requested value representation
     * @throws IllegalArgumentException if {@code dataType} is unsupported
     */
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

    /**
     * Sorts values with bubble sort, completing one pass over the remaining
     * unsorted prefix per iteration.
     *
     * @param values mutable list to sort
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed passes
     */
    private void bubbleSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        for (int end = values.size() - 1; end > 0; end--) {
            if (!limit.canContinue()) {
                return;
            }
            for (int i = 0; i < end; i++) {
                if (comparator.compare(values.get(i), values.get(i + 1)) > 0) {
                    swap(values, i, i + 1);
                }
            }
            limit.completeIteration();
        }
    }

    /**
     * Sorts values with insertion sort, inserting one next value into the
     * sorted prefix per iteration.
     *
     * @param values mutable list to sort
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed insertions
     */
    private void insertionSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        for (int i = 1; i < values.size(); i++) {
            if (!limit.canContinue()) {
                return;
            }
            JsonNode current = values.get(i);
            int position = i - 1;

            while (position >= 0
                    && comparator.compare(values.get(position), current) > 0) {
                values.set(position + 1, values.get(position));
                position--;
            }

            values.set(position + 1, current);
            limit.completeIteration();
        }
    }

    /**
     * Sorts values with selection sort, selecting and placing one next value
     * per iteration.
     *
     * @param values mutable list to sort
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed selections
     */
    private void selectionSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        for (int i = 0; i < values.size() - 1; i++) {
            if (!limit.canContinue()) {
                return;
            }
            int smallest = i;

            for (int j = i + 1; j < values.size(); j++) {
                if (comparator.compare(values.get(j), values.get(smallest)) < 0) {
                    smallest = j;
                }
            }

            swap(values, i, smallest);
            limit.completeIteration();
        }
    }

    /**
     * Sorts values with bottom-up merge sort.
     *
     * <p>Each iteration merges adjacent runs of the current width; the run
     * width doubles after each completed iteration.</p>
     *
     * @param values mutable list to sort
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed merge passes
     */
    private void mergeSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        if (values.size() < 2) {
            return;
        }

        for (int width = 1; width < values.size();) {
            if (!limit.canContinue()) {
                return;
            }

            List<JsonNode> merged = new ArrayList<>(values);
            for (int start = 0; start < values.size();) {
                int middle = start + Math.min(width, values.size() - start);
                int end = middle + Math.min(width, values.size() - middle);
                int leftIndex = start;
                int rightIndex = middle;
                int outputIndex = start;

                while (leftIndex < middle && rightIndex < end) {
                    if (comparator.compare(
                            values.get(leftIndex), values.get(rightIndex)) <= 0) {
                        merged.set(outputIndex++, values.get(leftIndex++));
                    } else {
                        merged.set(outputIndex++, values.get(rightIndex++));
                    }
                }

                while (leftIndex < middle) {
                    merged.set(outputIndex++, values.get(leftIndex++));
                }

                while (rightIndex < end) {
                    merged.set(outputIndex++, values.get(rightIndex++));
                }
                start = end;
            }

            values.clear();
            values.addAll(merged);
            limit.completeIteration();
            if (width > values.size() / 2) {
                break;
            }
            width *= 2;
        }
    }

    /**
     * Sorts the inclusive range from {@code low} to {@code high} using
     * quicksort and the middle element as the partition pivot.
     *
     * <p>One completed partition counts as one iteration. Recursive
     * partitions share the same limit.</p>
     *
     * @param values mutable list to sort
     * @param low first index of the range
     * @param high last index of the range
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed partitions
     */
    private void quickSort(
            List<JsonNode> values,
            int low,
            int high,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        if (low >= high || !limit.canContinue()) {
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

        limit.completeIteration();
        if (low < right) {
            quickSort(values, low, right, comparator, limit);
        }

        if (left < high) {
            quickSort(values, left, high, comparator, limit);
        }
    }

    /**
     * Sorts values with heap sort, first building a max heap and then
     * repeatedly moving its root to the end of the remaining range.
     *
     * <p>Each heapification during heap construction and each root extraction
     * counts as one iteration.</p>
     *
     * @param values mutable list to sort
     * @param comparator comparator defining the requested ordering
     * @param limit shared counter limiting completed heap operations
     */
    private void heapSort(
            List<JsonNode> values,
            Comparator<JsonNode> comparator,
            IterationLimit limit) {
        int size = values.size();

        for (int root = size / 2 - 1; root >= 0; root--) {
            if (!limit.canContinue()) {
                return;
            }
            heapify(values, size, root, comparator);
            limit.completeIteration();
        }

        for (int end = size - 1; end > 0; end--) {
            if (!limit.canContinue()) {
                return;
            }
            swap(values, 0, end);
            heapify(values, end, 0, comparator);
            limit.completeIteration();
        }
    }

    /**
     * Restores the max-heap property for the subtree rooted at the given
     * index, recursively correcting the affected child subtree if necessary.
     *
     * @param values list containing the heap
     * @param size exclusive end index of the heap range
     * @param root index of the subtree root
     * @param comparator comparator defining the heap's ordering
     */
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

    /**
     * Exchanges the values at two indices in a mutable list.
     *
     * @param values list to modify
     * @param first index of the first value
     * @param second index of the second value
     */
    private void swap(List<JsonNode> values, int first, int second) {
        JsonNode temporary = values.get(first);
        values.set(first, values.get(second));
        values.set(second, temporary);
    }

    /**
     * Tracks completed iterations for one algorithm invocation.
     *
     * <p>A non-positive maximum means that no iteration limit is enforced.</p>
     */
    private static class IterationLimit {
        /** Maximum completed iterations, or a non-positive value if unlimited. */
        private final int maximum;

        /** Number of iterations completed so far. */
        private long completed;

        /**
         * Creates an iteration counter.
         *
         * @param maximum maximum completed iterations, or a non-positive value
         *                for no limit
         */
        private IterationLimit(int maximum) {
            this.maximum = maximum;
        }

        /**
         * Checks whether another iteration may begin.
         *
         * @return {@code true} if the counter is unlimited or below its maximum
         */
        private boolean canContinue() {
            return maximum <= 0 || completed < maximum;
        }

        /** Records one completed iteration. */
        private void completeIteration() {
            completed++;
        }
    }
}