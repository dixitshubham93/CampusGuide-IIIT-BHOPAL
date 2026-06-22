package com.Shubham.CampusGuide.faculty;

public enum FacultyCategory {
    REGULAR("NSM0104"),
    CONTRACT("NSM0041"),
    ADJUNCT("NSM0103"),
    VISITING("NSM0042");

    private final String nestedCode;

    FacultyCategory(String nestedCode) {
        this.nestedCode = nestedCode;
    }

    public String getNestedCode() {
        return nestedCode;
    }
}
