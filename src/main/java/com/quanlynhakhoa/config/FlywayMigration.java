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
            // Công tắc demo: nạp thêm migration lặp lại dữ liệu demo (R__, không có số phiên bản nên không trùng V9 thật) cho DB trống.
            config.locations("classpath:db/migration", "classpath:db/demo");
        } else {
            // Nếu từng bật demo rồi tắt, bản demo đã nằm trong lịch sử nhưng không được nạp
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
