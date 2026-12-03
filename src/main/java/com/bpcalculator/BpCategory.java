package com.bpcalculator;

public enum BpCategory {
    LOW("Low Blood Pressure"),
    IDEAL("Ideal Blood Pressure"),
    PRE_HIGH("Pre-High Blood Pressure"),
    HIGH("High Blood Pressure");

    private final String displayName;

    BpCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
