package com.niet.dlms.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Root serializable container holding all DLMS domain records.
 */
public class LibraryStore implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Book> booksMap = new LinkedHashMap<>();
    private final Map<String, User> usersMap = new LinkedHashMap<>();
    private final Map<String, DigitalResource> digitalResourcesMap = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<FineRecord> fineRecords = new ArrayList<>();

    public Map<String, Book> getBooksMap() {
        return booksMap;
    }

    public Map<String, User> getUsersMap() {
        return usersMap;
    }

    public Map<String, DigitalResource> getDigitalResourcesMap() {
        return digitalResourcesMap;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public List<FineRecord> getFineRecords() {
        return fineRecords;
    }
}
