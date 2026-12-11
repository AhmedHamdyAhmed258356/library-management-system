package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.db.SeedData;

/** Development helper: creates the database file and seeds the sample data, then exits. */
public final class SeedOnly {
    public static void main(String[] args) throws Exception {
        Database.init(System.getProperty("lms.db", "data/library.db"));
        SchemaBootstrap.ensureSchema();
        if (!SeedData.isSeeded()) {
            SeedData.seed();
        }
        System.out.println("Seeded " + System.getProperty("lms.db", "data/library.db"));
        System.exit(0);
    }
    private SeedOnly() { }
}
