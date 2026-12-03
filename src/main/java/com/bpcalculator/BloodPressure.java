package com.bpcalculator;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class BloodPressure {
    public static final int SYSTOLIC_MIN = 70;
    public static final int SYSTOLIC_MAX = 190;
    public static final int DIASTOLIC_MIN = 40;
    public static final int DIASTOLIC_MAX = 100;

    @Min(value = SYSTOLIC_MIN, message = "Invalid Systolic Value")
    @Max(value = SYSTOLIC_MAX, message = "Invalid Systolic Value")
    private Integer systolic;

    @Min(value = DIASTOLIC_MIN, message = "Invalid Diastolic Value")
    @Max(value = DIASTOLIC_MAX, message = "Invalid Diastolic Value")
    private Integer diastolic;

    public BloodPressure() {
    }

    public BloodPressure(int systolic, int diastolic) {
        this.systolic = systolic;
        this.diastolic = diastolic;
    }

    public Integer getSystolic() {
        return systolic;
    }

    public void setSystolic(Integer systolic) {
        this.systolic = systolic;
    }

    public Integer getDiastolic() {
        return diastolic;
    }

    public void setDiastolic(Integer diastolic) {
        this.diastolic = diastolic;
    }

    public BpCategory getCategory() {
        if (systolic == null || diastolic == null) {
            return null;
        }
        if (systolic >= 140 || diastolic >= 90) {
            return BpCategory.HIGH;
        }
        if (systolic < 90 && diastolic < 60) {
            return BpCategory.LOW;
        }
        if (systolic >= 120 || diastolic >= 80) {
            return BpCategory.PRE_HIGH;
        }
        return BpCategory.IDEAL;
    }
}
