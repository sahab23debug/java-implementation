package com.niet.dlms.service;

import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.User;
import java.util.Optional;

/**
 * Handles user authentication against the in-memory LibraryStore.
 */
public class AuthenticationService {
    private final LibraryStore store;

    public AuthenticationService(LibraryStore store) {
        this.store = store;
    }

    public Optional<User> authenticate(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        return store.getUsersMap().values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username.trim()) && u.login(password))
                .findFirst();
    }
}
