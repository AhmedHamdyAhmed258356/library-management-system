package lms.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Owns the JDBC connection string.
 *
 * The application uses a file-backed SQLite database, so the library needs no
 * server installation: the whole database is one file that can be copied or
 * backed up. Foreign keys are switched on for every connection because SQLite
 * leaves them off by default.
 */
public final class Database {

    private static String jdbcUrl = "jdbc:sqlite:data/library.db";

    private Database() { }

    public static void init(String dbFile) {
        try {
            Path path = Paths.get(dbFile).toAbsolutePath();
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            jdbcUrl = "jdbc:sqlite:" + path;
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot create the database folder", ex);
        }
    }

    /** Loads the SQLite JDBC driver once, so DriverManager knows the jdbc:sqlite: scheme. */
    private static void loadDriver() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("The SQLite JDBC driver (sqlite-jdbc.jar) is missing from the classpath.", ex);
        }
    }

    public static Connection connect() throws SQLException {
        loadDriver();
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public static String url() {
        return jdbcUrl;
    }

    /** Just the database file name, for the status bar. A full machine path means nothing to the reader. */
    public static String fileName() {
        String path = jdbcUrl.replace("jdbc:sqlite:", "");
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slash >= 0 ? path.substring(slash + 1) : path;
    }
}
