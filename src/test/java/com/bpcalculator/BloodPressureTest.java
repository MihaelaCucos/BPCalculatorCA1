package com.bpcalculator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BloodPressureTest {
    @ParameterizedTest
    @CsvSource({
            "89,59,LOW",
            "90,50,IDEAL",
            "80,60,IDEAL",
            "119,79,IDEAL",
            "90,59,IDEAL",
            "89,60,IDEAL",
            "120,70,PRE_HIGH",
            "120,79,PRE_HIGH",
            "110,80,PRE_HIGH",
            "119,80,PRE_HIGH",
            "139,89,PRE_HIGH",
            "140,70,HIGH",
            "110,90,HIGH",
            "139,90,HIGH",
            "70,90,HIGH",
            "70,100,HIGH"
    })
    void categoryReturnsExpectedCategory(int systolic, int diastolic, BpCategory expected) {
        assertEquals(expected, new BloodPressure(systolic, diastolic).getCategory());
    }

    @Test
    void defaultPageValuesAreExpected() {
        BloodPressure reading = new BloodPressure(100, 60);

        assertEquals(100, reading.getSystolic());
        assertEquals(60, reading.getDiastolic());
        assertEquals(BpCategory.IDEAL, reading.getCategory());
    }

    @Test
    void missingSystolicOrDiastolicReturnsNoCategory() {
        assertNull(new BloodPressure().getCategory());

        BloodPressure missingSystolic = new BloodPressure();
        missingSystolic.setDiastolic(60);
        assertNull(missingSystolic.getCategory());

        BloodPressure missingDiastolic = new BloodPressure();
        missingDiastolic.setSystolic(100);
        assertNull(missingDiastolic.getCategory());
    }
}
