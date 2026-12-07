package com.quanlynhakhoa.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalTime;
import java.util.Properties;

/**
 * Cấu hình sao lưu ngoài JAR; không chứa mật khẩu.
 */
public final class AppConfig {

    /**
     * Thông số lịch sao lưu tự động.
     */
    public record LichTuDong(boolean bat, LocalTime gio, boolean hangTuan, int soBanGiu, String maTK) {

        /**
         * Kiểm tra lịch sao lưu hợp lệ.
         */
        public LichTuDong {
            if (gio == null || soBanGiu < 1 || soBanGiu > 365 || (bat && (maTK == null || !maTK.matches("TK\\d{3}")))) {
                throw new IllegalArgumentException("Lịch sao lưu không hợp lệ (giữ 1–365 bản, cần người quản lý).");
            }
        }
    }
    private final Path file;

    /**
     * Đọc cấu hình từ file mặc định cạnh ứng dụng.
     */
    public AppConfig() {
        this(Path.of(System.getProperty("bclinic.app.config", DuongDanUngDung.thuMuc().resolve("app.properties").toString())));
    }

    public AppConfig(Path file) {
        this.file = file;
    }

    /**
     * Đọc file app.properties.
     */
    private Properties doc() {
        Properties p = new Properties();
        if (Files.exists(file))try (var in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được app.properties", e);
        }
        return p;
    }

    /**
     * Lấy thư mục sao lưu đã cấu hình.
     */
    public synchronized String thuMuc() {
        return doc().getProperty("backup.dir", "");
    }

    /**
     * Công tắc dữ liệu demo: bật khi cài đặt lần đầu trên DB trống.
     */
    public synchronized boolean demo() {
        return Boolean.parseBoolean(doc().getProperty("demo.enabled", "false"));
    }

    /**
     * Lấy đường dẫn file lịch sử sao lưu.
     */
    public synchronized Path fileLichSu() {
        String value = doc().getProperty("backup.history.file", "backups/backup-history.csv");
        Path path = Path.of(value);
        return (path.isAbsolute() ? path : DuongDanUngDung.thuMuc().resolve(path)).toAbsolutePath().normalize();
    }

    /**
     * Đọc lịch sao lưu tự động.
     */
    public synchronized LichTuDong lich() {
        var p = doc();
        return new LichTuDong(Boolean.parseBoolean(p.getProperty("backup.auto.enabled", "false")), LocalTime.parse(p.getProperty("backup.auto.time", "22:00")),
                p.getProperty("backup.auto.period", "DAILY").equals("WEEKLY"), Integer.parseInt(p.getProperty("backup.keep", "14")), p.getProperty("backup.auto.actor", ""));
    }

    /**
     * Kiểm tra và lưu thư mục, lịch sao lưu vào file.
     */
    public synchronized void luu(String dir, LichTuDong lich) {
        new QuyDinhSaoLuu(dir, fileLichSu(), 180);
        Properties p = doc();
        p.setProperty("backup.dir", dir);
        p.setProperty("backup.auto.enabled", Boolean.toString(lich.bat()));
        p.setProperty("backup.auto.time", lich.gio().toString());
        p.setProperty("backup.auto.period", lich.hangTuan() ? "WEEKLY" : "DAILY");
        p.setProperty("backup.keep", Integer.toString(lich.soBanGiu()));
        p.setProperty("backup.auto.actor", lich.maTK());
        try {
            Path target = file.toAbsolutePath();
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), "app-", ".tmp");
            try {
                try (var out = Files.newOutputStream(temp)) {
                    p.store(out, "BClinic backup settings");
                }
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Không lưu được cấu hình sao lưu", e);
        }
    }
}
