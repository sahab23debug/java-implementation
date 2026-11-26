package com.niet.dlms.model;

import java.io.Serializable;
import java.util.List;

/**
 * Abstract base class for all DLMS users with role-based access control.
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private String userId;
    private String username;
    private String passwordHash;
    private String fullName;
    private UserRole role;

    public User(String userId, String username, String passwordHash, String fullName, UserRole role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    public boolean login(String candidateHash) {
        return passwordHash != null && passwordHash.equals(candidateHash);
    }

    public abstract boolean canPerformAction(ActionType action);

    public abstract List<String> getPermittedNavigations();

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public UserRole getRole() {
        return role;
    }
}
