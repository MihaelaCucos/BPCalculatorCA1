package com.bpcalculator.integration;

import com.bpcalculator.BpCalculatorApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = BpCalculatorApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class BloodPressureIntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void servesHomePrivacyAndErrorPages() {
        assertPage("/", "BP Category Calculator CA1 December");
        assertPage("/Privacy", "Privacy Policy");
        assertPage("/Error", "An error occurred while processing your request.");
    }

    @Test
    void validFormPostRendersCalculatedCategory() {
        ResponseEntity<String> response = postReading(120, 79);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("Pre-High Blood Pressure"));
    }

    @Test
    void lowerSystolicAndHigherDiastolicUsesHighCategory() {
        ResponseEntity<String> response = postReading(75, 95);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("High Blood Pressure"));
    }

    @Test
    void equalReadingUsesPreHighCategory() {
        ResponseEntity<String> response = postReading(80, 80);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("Pre-High Blood Pressure"));
    }

    @Test
    void outOfRangeFormPostRendersValidationError() {
        ResponseEntity<String> response = postReading(69, 60);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("Invalid Systolic Value"));
    }

    private void assertPage(String path, String expectedText) {
        ResponseEntity<String> response = restTemplate.getForEntity(path, String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains(expectedText));
    }

    private ResponseEntity<String> postReading(int systolic, int diastolic) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("systolic", Integer.toString(systolic));
        form.add("diastolic", Integer.toString(diastolic));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        return restTemplate.postForEntity(
                "/",
                new HttpEntity<>(form, headers),
                String.class);
    }
}
