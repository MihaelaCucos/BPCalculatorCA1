package com.bpcalculator.deployment;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

@EnabledIfSystemProperty(named = "staging.base.url", matches = "https?://.+")
class StagingSmokeTest {
    private static String baseUrl;

    @BeforeAll
    static void configureBaseUrl() {
        baseUrl = System.getProperty("staging.base.url");
    }

    @Test
    void stagingHomePageIsAvailable() {
        given()
                .baseUri(baseUrl)
        .when()
                .get("/")
        .then()
                .statusCode(200)
                .body(containsString("BP Category Calculator"));
    }

    @Test
    void stagingCalculatorReturnsExpectedCategory() {
        given()
                .baseUri(baseUrl)
                .contentType("application/x-www-form-urlencoded")
                .formParam("systolic", "120")
                .formParam("diastolic", "79")
        .when()
                .post("/")
        .then()
                .statusCode(200)
                .body(containsString("Pre-High Blood Pressure"));
    }
}
