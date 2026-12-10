package pl.put.poznan.transformer.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import pl.put.poznan.transformer.rest.dto.SortRequest;
import pl.put.poznan.transformer.rest.dto.SortResult;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortingServiceTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final List<String> ALL_ALGORITHMS = Arrays.asList(
            "bubble", "insertion", "selection", "merge", "quick", "heap");

    private final SortingService sortingService = new SortingService();

    @Test
    void sortsNumbersWithEverySupportedAlgorithm() throws Exception {
        SortRequest request = request(
                "integer",
                "[8,-3,5,1,1]",
                ALL_ALGORITHMS,
                "ascending");
        JsonNode expected = OBJECT_MAPPER.readTree("[-3,1,1,5,8]");

        List<SortResult> results = sortingService.sort(request);

        assertEquals(ALL_ALGORITHMS.size(), results.size());
        for (SortResult result : results) {
            assertEquals(expected, result.getSortedValues());
            assertTrue(result.getExecutionTimeMs() >= 0.0);
        }
    }

    @Test
    void sortsTextDescendingWithEverySupportedAlgorithm() throws Exception {
        SortRequest request = request(
                "text",
                "[\"pear\",\"apple\",\"banana\"]",
                ALL_ALGORITHMS,
                "descending");
        JsonNode expected = OBJECT_MAPPER.readTree(
                "[\"pear\",\"banana\",\"apple\"]");

        List<SortResult> results = sortingService.sort(request);

        for (SortResult result : results) {
            assertEquals(expected, result.getSortedValues());
        }
    }

    @Test
    void rejectsAnEmptyDataset() throws Exception {
        SortRequest request = request(
                "integer", "[]", Arrays.asList("quick"), "ascending");

        assertThrows(IllegalArgumentException.class,
                () -> sortingService.sort(request));
    }

    @Test
    void stopsAfterTheRequestedNumberOfCompletedIterations() throws Exception {
        SortRequest request = request(
                "integer",
                "[4,1,5,2,3]",
                ALL_ALGORITHMS,
                "ascending");
        request.setIterationLimit(1);
        JsonNode sortedValues = OBJECT_MAPPER.readTree("[1,2,3,4,5]");
        Set<JsonNode> expectedValues = new HashSet<>();
        OBJECT_MAPPER.readTree("[4,1,5,2,3]").forEach(expectedValues::add);

        List<SortResult> results = sortingService.sort(request);

        for (SortResult result : results) {
            assertEquals(5, result.getSortedValues().size());
            Set<JsonNode> actualValues = new HashSet<>();
            result.getSortedValues().forEach(actualValues::add);
            assertEquals(expectedValues, actualValues);
            assertNotEquals(sortedValues, result.getSortedValues(),
                    result.getAlgorithm() + " should stop before sorting is complete");
        }
    }

    @Test
    void nonPositiveIterationLimitsRunToCompletion() throws Exception {
        for (int iterationLimit : Arrays.asList(0, -1)) {
            SortRequest request = request(
                    "integer", "[4,1,5,2,3]", ALL_ALGORITHMS, "ascending");
            request.setIterationLimit(iterationLimit);

            List<SortResult> results = sortingService.sort(request);

            for (SortResult result : results) {
                assertEquals(OBJECT_MAPPER.readTree("[1,2,3,4,5]"),
                        result.getSortedValues());
            }
        }
    }

    @Test
    void iterationLimitAboveRequiredStepsRunsToCompletion() throws Exception {
        SortRequest request = request(
                "integer", "[4,1,5,2,3]", ALL_ALGORITHMS, "ascending");
        request.setIterationLimit(1000);

        List<SortResult> results = sortingService.sort(request);

        for (SortResult result : results) {
            assertEquals(OBJECT_MAPPER.readTree("[1,2,3,4,5]"),
                    result.getSortedValues());
        }
    }

    @Test
    void rejectsAnEmptyAlgorithmSelection() throws Exception {
        SortRequest request = request(
                "integer", "[2,1]", Arrays.asList(), "ascending");

        assertThrows(IllegalArgumentException.class,
                () -> sortingService.sort(request));
    }

    @Test
    void allowsSelectingJustOneAlgorithm() throws Exception {
        SortRequest request = request(
                "integer", "[2,1]", Arrays.asList("quick"), "ascending");

        List<SortResult> results = sortingService.sort(request);

        assertEquals(1, results.size());
        assertEquals("quick", results.get(0).getAlgorithm());
        assertEquals(OBJECT_MAPPER.readTree("[1,2]"),
                results.get(0).getSortedValues());
    }

    @Test
    void rejectsSelectingAnAlgorithmMoreThanOnce() throws Exception {
        SortRequest request = request(
                "integer", "[2,1]", Arrays.asList("quick", "QUICK"), "ascending");

        assertThrows(IllegalArgumentException.class,
                () -> sortingService.sort(request));
    }

    @Test
    void sortsObjectsByAColumnWithEverySupportedAlgorithm() throws Exception {
        SortRequest request = request(
                null,
                "[{\"name\":\"Ada\",\"age\":30},{\"name\":\"Bob\",\"age\":20}]",
                ALL_ALGORITHMS,
                "ascending");
        request.setColumn("age");

        List<SortResult> results = sortingService.sort(request);

        assertEquals(ALL_ALGORITHMS.size(), results.size());
        for (SortResult result : results) {
            assertEquals(
                    OBJECT_MAPPER.readTree(
                            "[{\"name\":\"Bob\",\"age\":20},{\"name\":\"Ada\",\"age\":30}]"),
                    result.getSortedValues());
        }
    }

    @Test
    void rejectsAnInvalidObjectColumn() throws Exception {
        SortRequest request = request(
                null,
                "[{\"name\":\"Ada\",\"age\":30},{\"name\":\"Bob\",\"age\":20}]",
                Arrays.asList("quick"),
                "ascending");
        request.setColumn("salary");

        assertThrows(IllegalArgumentException.class,
                () -> sortingService.sort(request));
    }

    @Test
    void rejectsAnUnsupportedAlgorithm() throws Exception {
        SortRequest request = request(
                "integer", "[2,1]", Arrays.asList("unknown"), "ascending");

        assertThrows(IllegalArgumentException.class,
                () -> sortingService.sort(request));
    }

    private SortRequest request(
            String dataType,
            String jsonValues,
            List<String> algorithms,
            String order) throws Exception {
        SortRequest request = new SortRequest();
        request.setDataType(dataType);
        request.setValues(OBJECT_MAPPER.readTree(jsonValues));
        request.setAlgorithms(algorithms);
        request.setOrder(order);
        return request;
    }
}
