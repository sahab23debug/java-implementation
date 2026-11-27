package com.niet.dlms.persistence;

import com.niet.dlms.model.AdminUser;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.DigitalResource;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.StudentUser;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Handles atomic Java object serialization to and from dlms_data.dat.
 */
public class DataPersistenceManager {
    private static final String DATA_FILE = "dlms_data.dat";

    public static synchronized void saveState(LibraryStore store) throws IOException {
        File targetFile = new File(DATA_FILE);
        File tempFile = new File(DATA_FILE + ".tmp");
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(tempFile))) {
            oos.writeObject(store);
        }
        if (tempFile.exists()) {
            if (targetFile.exists()) {
                targetFile.delete();
            }
            tempFile.renameTo(targetFile);
        }
    }

    public static synchronized LibraryStore loadState() {
        File targetFile = new File(DATA_FILE);
        if (!targetFile.exists()) {
            return createDefaultSeedStore();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(targetFile))) {
            Object obj = ois.readObject();
            if (obj instanceof LibraryStore) {
                return (LibraryStore) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            // Fall back cleanly to default seed data if file is missing or corrupt
        }
        return createDefaultSeedStore();
    }

    private static LibraryStore createDefaultSeedStore() {
        LibraryStore store = new LibraryStore();

        store.getUsersMap().put("USR-1001", new AdminUser("USR-1001", "admin", "admin123", "Sushant Tripathi"));
        store.getUsersMap().put("USR-2001", new StudentUser("USR-2001", "student", "student123", "Varun Kumar"));

        store.getBooksMap().put("BK-1042",
                new Book("BK-1042", "Core Java Volume I", "Cay Horstmann", "Java Programming", "978-0137673629", 5));
        store.getBooksMap().put("BK-1088",
                new Book("BK-1088", "Java: The Complete Reference", "Herbert Schildt", "Java Programming", "978-1260463415", 3));
        store.getBooksMap().put("BK-1105",
                new Book("BK-1105", "Effective Java", "Joshua Bloch", "Software Engineering", "978-0134685991", 4));
        store.getBooksMap().put("BK-1120",
                new Book("BK-1120", "Head First Java", "Kathy Sierra", "Java Programming", "978-1491910771", 4));
        store.getBooksMap().put("BK-1145",
                new Book("BK-1145", "Java Concurrency in Practice", "Brian Goetz", "Java Programming", "978-0321349606", 2));

        store.getDigitalResourcesMap().put("DR-3001",
                new DigitalResource("DR-3001", "Oracle Java Documentation", "Oracle", "Java Programming", "Web Guide",
                        "https://docs.oracle.com/javase/tutorial/"));
        store.getDigitalResourcesMap().put("DR-3002",
                new DigitalResource("DR-3002", "CCSE0355 OOTs Lecture Notes", "NIET CSE Dept", "Courseware", "PDF",
                        "https://example.edu/dlms/ccse0355-notes.pdf"));

        return store;
    }
}
