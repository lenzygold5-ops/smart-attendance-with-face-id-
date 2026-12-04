package com.smartcampus.model;

/**
 * Staff access levels. Only super administrators can create or remove sub-admins.
 */
public enum AdminRole {

    SUPER_ADMIN("SUPER_ADMIN", "Super Administrator"),
    SUB_ADMIN("SUB_ADMIN", "Sub-Administrator");

    private final String databaseValue;
    private final String label;

    AdminRole(String databaseValue, String label) {
        this.databaseValue = databaseValue;
        this.label = label;
    }

    public String databaseValue() {
        return databaseValue;
    }

    public String label() {
        return label;
    }

    public static AdminRole fromDatabase(String value) {
        if (value != null) {
            for (AdminRole role : values()) {
                if (role.databaseValue.equalsIgnoreCase(value)) {
                    return role;
                }
            }
        }
        return SUB_ADMIN;
    }
}
