package com.niet.dlms.model;

import java.util.List;

/**
 * Administrator user with full library management privileges.
 */
public class AdminUser extends User {
    private static final long serialVersionUID = 1L;

    public AdminUser(String userId, String username, String passwordHash, String fullName) {
        super(userId, username, passwordHash, fullName, UserRole.ADMIN);
    }

    @Override
    public boolean canPerformAction(ActionType action) {
        return true;
    }

    @Override
    public List<String> getPermittedNavigations() {
        return List.of("Dashboard", "Book Catalog", "Issue/Return", "Users Log", "Digital Hub", "Reports");
    }
}
