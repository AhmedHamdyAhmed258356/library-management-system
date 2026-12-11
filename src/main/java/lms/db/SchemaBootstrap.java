package lms.db;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Applies sql/schema.sql when the application starts.
 *
 * The script is the single source of truth for the design: the same file is
 * printed in the report, so the database that runs and the database that is
 * documented cannot drift apart.
 */
public final class SchemaBootstrap {

    private SchemaBootstrap() { }

    public static void ensureSchema() throws SQLException, IOException {
        String script = readSchema();
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            for (String statement : script.split(";\\s*\\r?\\n")) {
                String sql = stripComments(statement).trim();
                if (!sql.isEmpty()) {
                    st.execute(sql);
                }
            }
        }
    }

    private static String readSchema() throws IOException {
        try (InputStream in = SchemaBootstrap.class.getResourceAsStream("/sql/schema.sql")) {
            if (in != null) {
                return new String(readAll(in), StandardCharsets.UTF_8);
            }
        }
        Path onDisk = Paths.get("sql", "schema.sql");
        if (Files.exists(onDisk)) {
            return new String(Files.readAllBytes(onDisk), StandardCharsets.UTF_8);
        }
        throw new IOException("sql/schema.sql was not found");
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static String stripComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}
