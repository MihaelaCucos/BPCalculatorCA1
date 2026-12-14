package com.bpcalculator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BloodPressureController.class)
class BloodPressureControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void getHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BP Category Calculator CA1 December")))
                .andExpect(content().string(containsString(
                        "<title>BP Category Calculator CA1 December - BPCalculator</title>")))
                .andExpect(content().string(containsString(
                        "integrity=\"sha384-xOolHFLEh07PJGoPkLv1IbcEPTNtaed2xpHsD9ESMhqIYd0nLMwNLD69Npy4HI+N\"")))
                .andExpect(content().string(containsString("crossorigin=\"anonymous\"")))
                .andExpect(content().string(containsString("for=\"systolic\"")))
                .andExpect(content().string(containsString("id=\"systolic\"")))
                .andExpect(content().string(containsString("for=\"diastolic\"")))
                .andExpect(content().string(containsString("id=\"diastolic\"")))
                .andExpect(content().string(containsString("Recent results")))
                .andExpect(content().string(containsString("result-history.js")));
    }

    @Test
    void validPostRendersCategory() throws Exception {
        mockMvc.perform(post("/").param("systolic", "120").param("diastolic", "79"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pre-High Blood Pressure")));
    }

    @Test
    void validPostIncludesDataNeededForBrowserHistory() throws Exception {
        String historyEntryId = "2bb6bd49-63e6-40cf-8943-92d6051dc951";

        mockMvc.perform(post("/")
                        .param("systolic", "120")
                        .param("diastolic", "79")
                        .param("historyEntryId", historyEntryId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-systolic=\"120\"")))
                .andExpect(content().string(containsString("data-diastolic=\"79\"")))
                .andExpect(content().string(containsString("data-category=\"Pre-High Blood Pressure\"")))
                .andExpect(content().string(containsString("data-history-entry-id=\"" + historyEntryId + "\"")))
                .andExpect(content().string(matchesPattern(
                        "(?s).*id=\"historyEntryId\"[^>]*value=\"" + historyEntryId + "\".*")));
    }

    @Test
    void validPostWithoutHistoryIdGeneratesAnIdForTheResult() throws Exception {
        mockMvc.perform(post("/").param("systolic", "120").param("diastolic", "79"))
                .andExpect(status().isOk())
                .andExpect(content().string(matchesPattern(
                        "(?s).*id=\"historyEntryId\"[^>]*value=\"[0-9a-fA-F-]{36}\".*")));
    }

    @Test
    void invalidPostDoesNotRenderAHistoryResult() throws Exception {
        mockMvc.perform(post("/")
                        .param("systolic", "69")
                        .param("diastolic", "60")
                        .param("historyEntryId", "not-a-valid-result"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"calculationResult\""))));
    }

    @Test
    void equalSystolicAndDiastolicUsesPreHighCategory() throws Exception {
        mockMvc.perform(post("/").param("systolic", "80").param("diastolic", "80"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pre-High Blood Pressure")));
    }

    @Test
    void higherDiastolicUsesHighCategoryEvenWhenSystolicIsLower() throws Exception {
        mockMvc.perform(post("/").param("systolic", "75").param("diastolic", "95"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("High Blood Pressure")));
    }

    @Test
    void outOfRangePostRendersRangeError() throws Exception {
        mockMvc.perform(post("/").param("systolic", "69").param("diastolic", "60"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Invalid Systolic Value")));
    }

    @Test
    void privacyPageLoads() throws Exception {
        mockMvc.perform(get("/Privacy"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Privacy Policy")))
                .andExpect(content().string(containsString("<title>Privacy Policy - BPCalculator</title>")));
    }

    @Test
    void errorPageLoads() throws Exception {
        mockMvc.perform(get("/Error"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Error")))
                .andExpect(content().string(containsString("<title>Error - BPCalculator</title>")));
    }

    @Test
    void missingReadingValuesDoNotCauseSystolicOrderError() throws Exception {
        mockMvc.perform(post("/").param("diastolic", "80"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/").param("systolic", "120"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/"))
                .andExpect(status().isOk());
    }
}
