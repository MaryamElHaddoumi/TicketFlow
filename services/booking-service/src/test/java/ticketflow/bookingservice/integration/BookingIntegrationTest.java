package ticketflow.bookingservice.integration;

import org.junit.jupiter.api.Test;
import org.flywaydb.core.Flyway;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class BookingIntegrationTest {

    @Container
    static final MariaDBContainer mariaDB =
            new MariaDBContainer("mariadb:10.11")
                    .withDatabaseName("booking_test")
                    .withUsername("test")
                    .withPassword("test");

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                mariaDB.getJdbcUrl(),
                mariaDB.getUsername(),
                mariaDB.getPassword()
        );
    }

    private void migrateDatabase() {
        Flyway.configure()
                .dataSource(
                        mariaDB.getJdbcUrl(),
                        mariaDB.getUsername(),
                        mariaDB.getPassword()
                )
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @Test
    void shouldConnectToMariaDB() throws SQLException {

        assertTrue(mariaDB.isRunning());

        try (Connection connection = getConnection()) {
            assertTrue(connection.isValid(5));
        }
    }

    @Test
    void shouldApplyFlywayMigrations() throws SQLException {

        migrateDatabase();

        try (
                Connection connection = getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT COUNT(*) FROM flyway_schema_history " +
                        "WHERE success = 1 AND version IN ('1', '2', '3', '4')"
                )
        ) {
            assertTrue(result.next());
            assertEquals(4, result.getInt(1));
        }
    }

    @Test
    void shouldCreateBookingsTable() throws SQLException {

        migrateDatabase();

        try (
                Connection connection = getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SHOW TABLES LIKE 'bookings'"
                )
        ) {
            assertTrue(result.next());
        }
    }

    @Test
    void shouldCreateOutboxTable() throws SQLException {

        migrateDatabase();

        try (
                Connection connection = getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SHOW TABLES LIKE 'booking_outbox'"
                )
        ) {
            assertTrue(result.next());
        }
    }

    @Test
    void shouldInsertBooking() throws SQLException {

        migrateDatabase();

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try (Statement statement = connection.createStatement()) {

                int rows = statement.executeUpdate("""
                    INSERT INTO bookings (
                        customer_id,
                        event_id,
                        quantity,
                        total_price,
                        status,
                        created_at,
                        idempotency_key
                    )
                    VALUES (
                        1,
                        2,
                        2,
                        200.00,
                        'PENDING_PAYMENT',
                        CURRENT_TIMESTAMP,
                        'integration-test-001'
                    )
                    """);

                assertEquals(1, rows);

            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void shouldRejectInvalidQuantity() throws SQLException {

        migrateDatabase();

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try (Statement statement = connection.createStatement()) {

                assertThrows(SQLException.class, () ->
                        statement.executeUpdate("""
                            INSERT INTO bookings (
                                customer_id,
                                event_id,
                                quantity,
                                total_price,
                                status,
                                created_at
                            )
                            VALUES (
                                1,
                                2,
                                -1,
                                200.00,
                                'PENDING_PAYMENT',
                                CURRENT_TIMESTAMP
                            )
                            """)
                );

            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void shouldPreventDuplicateIdempotencyKey()
            throws SQLException {

        migrateDatabase();

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try (Statement statement = connection.createStatement()) {

                String sql = """
                    INSERT INTO bookings (
                        customer_id,
                        event_id,
                        quantity,
                        total_price,
                        status,
                        created_at,
                        idempotency_key
                    )
                    VALUES (
                        1,
                        2,
                        2,
                        200.00,
                        'PENDING_PAYMENT',
                        CURRENT_TIMESTAMP,
                        'duplicate-key-test'
                    )
                    """;

                assertEquals(1, statement.executeUpdate(sql));

                assertThrows(SQLException.class, () ->
                        statement.executeUpdate(sql)
                );

            } finally {
                connection.rollback();
            }
        }
    }
}