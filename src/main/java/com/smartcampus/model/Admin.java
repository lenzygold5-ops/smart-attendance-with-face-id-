package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * Immutable administrator account.
 * The {@link AdminRole} distinguishes full super-admins from delegated sub-admins.
 */
public record Admin(
        int id,
        String username,
        String fullname,
        String email,
        String password,
        AdminRole role,
        LocalDateTime createdAt
) {
    /** True when this account has full administrative privileges. */
    public boolean isSuperAdmin() {
        return role == AdminRole.SUPER_ADMIN;
    }

    /** Human-readable role name, defaulting to sub-admin when role is missing. */
    public String roleLabel() {
        return role == null ? AdminRole.SUB_ADMIN.label() : role.label();
    }

    /** Builds up to two uppercase initials for avatar placeholders. */
    public String initials() {
        String trimmed = fullname == null ? "" : fullname.trim();
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "A";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    @Override
    public String toString() {
        return fullname + " (" + roleLabel() + ")";
    }
}
