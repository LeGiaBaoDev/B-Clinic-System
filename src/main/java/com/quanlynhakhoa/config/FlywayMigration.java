package com.quanlynhakhoa.config;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

public class FlywayMigration {
    private FlywayMigration() {}

    public static void migrate() {
        DatabaseConnection db = DatabaseConnection.getInstance();

        boolean demo = new AppConfig().demo();
        var config = Flyway.configure()
                .dataSource(db.getDataSource())
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .validateOnMigrate(true);
        if (demo) {
            // Công tắc demo: nạp thêm migration dữ liệu demo (V9) cho DB trống.
            config.locations("classpath:db/migration", "classpath:db/demo");
        } else {
            // Nếu từng bật demo rồi tắt, V9 đã nằm trong lịch sử nhưng không được nạp
            // (9 > V5 nên bị coi là "future"); bỏ qua để không lỗi validate.
            config.ignoreMigrationPatterns("*:missing", "*:future");
        }
        Flyway flyway = config.load();

        MigrateResult result = flyway.migrate();
        System.out.printf("[Flyway] Migration hoàn tất — %d file đã chạy, version hiện tại: %s%n",
                result.migrationsExecuted,
                result.targetSchemaVersion);
    }
}
