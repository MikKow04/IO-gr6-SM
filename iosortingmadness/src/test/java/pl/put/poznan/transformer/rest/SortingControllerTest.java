package pl.put.poznan.transformer.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import pl.put.poznan.transformer.app.TextTransformerApplication;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = TextTransformerApplication.class)
@AutoConfigureMockMvc
class SortingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sortsOneDimensionalDataThroughRestApi() throws Exception {
        mockMvc.perform(post("/api/sort")
                        .contentType("application/json")
                        .content("{\"dataType\":\"integer\","
                                + "\"values\":[5,1,3],"
                                + "\"algorithms\":[\"bubble\",\"quick\",\"heap\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(3))
                .andExpect(jsonPath("$.results[0].algorithm").value("bubble"))
                .andExpect(jsonPath("$.results[0].sortedValues").isArray())
                .andExpect(jsonPath("$.results[0].sortedValues[0]").value(1))
                .andExpect(jsonPath("$.results[0].sortedValues[1]").value(3))
                .andExpect(jsonPath("$.results[0].sortedValues[2]").value(5))
                .andExpect(jsonPath("$.results[0].executionTimeMs")
                        .value(greaterThanOrEqualTo(0.0)));
    }

    @Test
    void returnsBadRequestForAnEmptyDataset() throws Exception {
        mockMvc.perform(post("/api/sort")
                        .contentType("application/json")
                        .content("{\"dataType\":\"integer\","
                                + "\"values\":[],\"algorithms\":[\"quick\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsPartiallySortedValuesWhenIterationLimitIsReached()
            throws Exception {
        mockMvc.perform(post("/api/sort")
                        .contentType("application/json")
                        .content("{\"dataType\":\"integer\","
                                + "\"values\":[4,3,2,1],"
                                + "\"algorithms\":[\"bubble\"],"
                                + "\"iterationLimit\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].sortedValues")
                        .value(org.hamcrest.Matchers.contains(3, 2, 1, 4)));
    }
}
