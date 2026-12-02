package com.quanlynhakhoa.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

import com.quanlynhakhoa.util.PasswordHasher;

/**
 * Chạy migration CSDL khi khởi động ứng dụng.
 */
public class FlywayMigration {

    private FlywayMigration() {
    }

    /**
     * Chạy Flyway, nạp dữ liệu demo nếu được bật, rồi băm lại mật khẩu cũ.
     */
    public static void migrate() {
        DatabaseConnection db = DatabaseConnection.getInstance();

        boolean demo = new AppConfig().demo() && !coDuLieuThat(db);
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
            // Nếu từng bật demo rồi tắt, bản demo (R__) đã nằm trong lịch sử nhưng không được nạp; chỉ bỏ qua
            // loại này, để migration V bị mất hoặc DB mới hơn app vẫn báo lỗi như trước.
            config.ignoreMigrationPatterns("repeatable:missing");
        }
        Flyway flyway = config.load();

        MigrateResult result = flyway.migrate();
        System.out.printf("[Flyway] Migration hoàn tất — %d file đã chạy, version hiện tại: %s%n",
                result.migrationsExecuted,
                result.targetSchemaVersion);
        bamMatKhauCu(db);
    }

    /**
     * Kiểm tra DB đã có dữ liệu thật; nếu có thì không nạp tài khoản demo.
     */
    private static boolean coDuLieuThat(DatabaseConnection db) {
        try (Connection c = db.getConnection(); var st = c.createStatement(); ResultSet r = st.executeQuery("SELECT CASE WHEN OBJECT_ID('PhieuKham','U') IS NOT NULL"
                + " AND EXISTS(SELECT 1 FROM PhieuKham) THEN 1 ELSE 0 END")) {
            boolean co = r.next() && r.getInt(1) == 1;
            if (co) {
                System.out.println("[Flyway] demo.enabled=true nhưng DB đã có dữ liệu thật: bỏ qua dữ liệu demo.");
            }
            return co;
        } catch (SQLException e) {
            throw new IllegalStateException("Không kiểm tra được DB trước khi nạp dữ liệu demo.", e);
        }
    }

    /**
     * Băm lại mật khẩu thô cũ (V2) sang PBKDF2 sau khi migrate.
     */
    private static void bamMatKhauCu(DatabaseConnection db) {
        try (Connection c = db.getConnection(); var st = c.createStatement(); ResultSet r = st.executeQuery("SELECT maTK, matKhau FROM TaiKhoan WHERE matKhau NOT LIKE 'PBKDF2$%'")) {
            var cu = new java.util.LinkedHashMap<String, String>();
            while (r.next()) {
                cu.put(r.getString(1), r.getString(2));
            }
            try (var ps = c.prepareStatement("UPDATE TaiKhoan SET matKhau=? WHERE maTK=? AND matKhau=?")) {
                for (var e : cu.entrySet()) {
                    if (e.getValue().matches("[a-fA-F0-9]{64}")) {
                        continue; // SHA-256 một chiều: không biết mật khẩu gốc, sẽ nâng cấp khi đăng nhập
                    }
                    ps.setString(1, PasswordHasher.bam(e.getValue()));
                    ps.setString(2, e.getKey());
                    ps.setString(3, e.getValue());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không băm lại được mật khẩu cũ.", e);
        }
    }
}
