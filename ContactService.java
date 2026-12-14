
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ContactService implements AutoCloseable {

    private final Connection connection;

    // Connect to SQLite database
    public ContactService() throws SQLException {
        this("jdbc:sqlite:contacts.db");
    }

    public ContactService(String databaseUrl) throws SQLException {
        if (databaseUrl == null || databaseUrl.isBlank()) {
            throw new IllegalArgumentException("Database URL cannot be blank");
        }

        connection = DriverManager.getConnection(databaseUrl);
        createTable();
    }

    // Create contacts table if it does not exist
    private void createTable() throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS contacts (
                contact_id TEXT PRIMARY KEY NOT NULL,
                first_name TEXT NOT NULL CHECK(length(first_name) <= 10),
                last_name TEXT NOT NULL CHECK(length(last_name) <= 10),
                phone TEXT NOT NULL CHECK(length(phone) = 10
                    AND phone NOT GLOB '*[^0-9]*'),
                address TEXT NOT NULL CHECK(length(address) <= 30)
            )
            """;

        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    // Add a contact to the database
    public void addContact(Contact contact) throws SQLException {
        if (contact == null) {
            throw new IllegalArgumentException("Contact cannot be null");
        }

        String sql = """
            INSERT INTO contacts
            (contact_id, first_name, last_name, phone, address)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, contact.getContactId());
            statement.setString(2, contact.getFirstName());
            statement.setString(3, contact.getLastName());
            statement.setString(4, contact.getPhone());
            statement.setString(5, contact.getAddress());

            try {
                statement.executeUpdate();
            } catch (SQLException exception) {
                if (exception.getErrorCode() == 19) {
                    throw new IllegalArgumentException(
                        "Contact ID already exists or contact data is invalid",
                        exception
                    );
                }
                throw exception;
            }
        }
    }

    // Delete a contact by ID
    public void deleteContact(String contactId) throws SQLException {
        String sql = "DELETE FROM contacts WHERE contact_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, contactId);

            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException(
                    "Contact ID does not exist"
                );
            }
        }
    }

    // Update first name
    public void updateFirstName(String contactId, String firstName)
            throws SQLException {
        Contact contact = getContact(contactId);

        if (contact == null) {
            throw new IllegalArgumentException("Contact ID does not exist");
        }

        contact.setFirstName(firstName);
        updateField(contactId, "first_name", firstName);
    }

    // Update last name
    public void updateLastName(String contactId, String lastName)
            throws SQLException {
        Contact contact = getContact(contactId);

        if (contact == null) {
            throw new IllegalArgumentException("Contact ID does not exist");
        }

        contact.setLastName(lastName);
        updateField(contactId, "last_name", lastName);
    }

    // Update phone number
    public void updatePhone(String contactId, String phone)
            throws SQLException {
        Contact contact = getContact(contactId);

        if (contact == null) {
            throw new IllegalArgumentException("Contact ID does not exist");
        }

        contact.setPhone(phone);
        updateField(contactId, "phone", phone);
    }

    // Update address
    public void updateAddress(String contactId, String address)
            throws SQLException {
        Contact contact = getContact(contactId);

        if (contact == null) {
            throw new IllegalArgumentException("Contact ID does not exist");
        }

        contact.setAddress(address);
        updateField(contactId, "address", address);
    }

    // Update database field
    private void updateField(String contactId, String column, String value)
            throws SQLException {

        if (!column.equals("first_name")
                && !column.equals("last_name")
                && !column.equals("phone")
                && !column.equals("address")) {
            throw new IllegalArgumentException("Invalid contact field");
        }

        String sql = "UPDATE contacts SET " + column
                + " = ? WHERE contact_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.setString(2, contactId);

            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException(
                    "Contact ID does not exist"
                );
            }
        }
    }

    // Retrieve a contact by ID
    public Contact getContact(String contactId) throws SQLException {
        String sql = """
            SELECT contact_id, first_name, last_name, phone, address
            FROM contacts
            WHERE contact_id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, contactId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new Contact(
                        result.getString("contact_id"),
                        result.getString("first_name"),
                        result.getString("last_name"),
                        result.getString("phone"),
                        result.getString("address")
                    );
                }
            }
        }

        return null;
    }

    // Close database connection
    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
