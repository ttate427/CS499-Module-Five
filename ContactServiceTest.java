
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class ContactServiceTest {

    private ContactService service;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws SQLException {
        String databaseUrl = "jdbc:sqlite:" +
                tempDir.resolve("test-contacts.db");

        service = new ContactService(databaseUrl);
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (service != null) {
            service.close();
        }
    }

    private Contact createContact() {
        return new Contact(
                "001",
                "John",
                "Doe",
                "1234567890",
                "123 Main Street"
        );
    }

    @Test
    void testAddContact() throws SQLException {
        Contact contact = createContact();

        service.addContact(contact);

        assertNotNull(service.getContact("001"));
        assertEquals("John", service.getContact("001").getFirstName());
    }

    @Test
    void testAddDuplicateContact() throws SQLException {
        Contact contact = createContact();

        service.addContact(contact);

        assertThrows(IllegalArgumentException.class, () -> {
            service.addContact(contact);
        });
    }

    @Test
    void testDeleteContact() throws SQLException {
        Contact contact = createContact();

        service.addContact(contact);
        service.deleteContact("001");

        assertNull(service.getContact("001"));
    }

    @Test
    void testDeleteMissingContact() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.deleteContact("999");
        });
    }

    @Test
    void testUpdateFirstName() throws SQLException {
        service.addContact(createContact());

        service.updateFirstName("001", "Jane");

        assertEquals("Jane",
                service.getContact("001").getFirstName());
    }

    @Test
    void testUpdateLastName() throws SQLException {
        service.addContact(createContact());

        service.updateLastName("001", "Smith");

        assertEquals("Smith",
                service.getContact("001").getLastName());
    }

    @Test
    void testUpdatePhone() throws SQLException {
        service.addContact(createContact());

        service.updatePhone("001", "9876543210");

        assertEquals("9876543210",
                service.getContact("001").getPhone());
    }

    @Test
    void testUpdateAddress() throws SQLException {
        service.addContact(createContact());

        service.updateAddress("001", "456 Oak Street");

        assertEquals("456 Oak Street",
                service.getContact("001").getAddress());
    }

    @Test
    void testUpdateMissingContact() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.updateFirstName("999", "Jane");
        });
    }

    @Test
    void testContactDataPersistsAfterReopeningDatabase()
            throws SQLException {

        service.addContact(createContact());
        service.close();

        String databaseUrl = "jdbc:sqlite:" +
                tempDir.resolve("test-contacts.db");

        service = new ContactService(databaseUrl);

        Contact savedContact = service.getContact("001");

        assertNotNull(savedContact);
        assertEquals("John", savedContact.getFirstName());
        assertEquals("Doe", savedContact.getLastName());
        assertEquals("1234567890", savedContact.getPhone());
        assertEquals("123 Main Street", savedContact.getAddress());
    }
}
