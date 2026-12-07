package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

import com.quanlynhakhoa.config.AppConfig;
import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.config.DuongDanUngDung;
import com.quanlynhakhoa.dao.NhatKyHeThongDAO.LichSuSaoLuu;
import com.quanlynhakhoa.dao.NhatKyHeThongDAO.LichSuSaoLuuFile;
import com.quanlynhakhoa.dao.NhatKyHeThongDAO.LoaiSaoLuu;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.util.PasswordHasher;
import com.quanlynhakhoa.util.SessionManager;

/**
 * Sao lưu và khôi phục SQL Server qua master, ngoài giao dịch; chỉ Quản lý
 * dùng.
 */
public final class BackupDAO implements com.quanlynhakhoa.util.BackupScheduler.TacVu {

    /**
     * Mở kết nối tới SQL Server.
     */
    @FunctionalInterface
    public interface KetNoi {

        Connection mo() throws SQLException;
    }

    /**
     * Tạm dừng pool kết nối trong lúc bảo trì.
     */
    @FunctionalInterface
    public interface BaoTri {

        AutoCloseable batDau() throws Exception;
    }

    /**
     * Thông tin đọc từ header file sao lưu.
     */
    public record ThongTinBanSaoLuu(String database, LocalDateTime ngay, long kichThuoc, int loai, int viTri) {

    }

    /**
     * Kết quả khôi phục gồm bản an toàn và cảnh báo.
     */
    public record KetQuaKhoiPhuc(String banAnToan, String canhBao) {

    }
    private static final ReentrantLock LOCK = new ReentrantLock();
    private static final java.util.regex.Pattern INVALID_PATH = java.util.regex.Pattern.compile("[';*?<>|\\[\\]\\r\\n]");
    private final String db;
    private final KetNoi data, master;
    private final BaoTri baoTri;
    private final AppConfig config;
    private final LichSuSaoLuuFile history;

    /**
     * Tạo DAO dùng database và cấu hình mặc định của ứng dụng.
     */
    public BackupDAO() {
        this(DatabaseConnection.getInstance().getDatabaseName(), DatabaseConnection.getInstance()::getConnection,
                DatabaseConnection.getInstance()::getMasterConnection, DatabaseConnection.getInstance()::tamDungDeKhoiPhuc,
                new AppConfig(), new LichSuSaoLuuFile(DuongDanUngDung.lichSuSaoLuu()));
    }

    /**
     * Tạo DAO với kết nối và cấu hình truyền vào, kiểm tra tên database.
     */
    public BackupDAO(String db, KetNoi data, KetNoi master, BaoTri baoTri, AppConfig config, LichSuSaoLuuFile history) {
        if (db == null || !db.matches("[A-Za-z][A-Za-z0-9_]{0,100}")) {
            throw new IllegalArgumentException("Tên database không hợp lệ.");
        }
        this.db = db;
        this.data = data;
        this.master = master;
        this.baoTri = baoTri;
        this.config = config;
        this.history = history;
    }

    /**
     * Kiểm tra có thao tác sao lưu hoặc khôi phục đang chạy.
     */
    public static boolean dangChay() {
        return LOCK.isLocked();
    }

    /**
     * Lấy giờ hiện tại theo múi giờ Việt Nam.
     */
    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    /**
     * Lấy mã tài khoản đang đăng nhập.
     */
    private String actor() {
        var tk = SessionManager.getInstance().getCurrentUser();
        if (tk == null) {
            throw new IllegalStateException("Vui lòng đăng nhập quản lý.");
        
        }return tk.getMaTK();
    }

    /**
     * Kiểm tra tài khoản là Quản lý hoạt động, và mật khẩu nếu có.
     */
    private void quyen(String tk, char[] password) throws Exception {
        try (var c = data.mo(); var p = c.prepareStatement("SELECT matKhau FROM TaiKhoan WHERE maTK=? AND vaiTro='QUANLY' AND trangThai=1")) {
            p.setString(1, tk);
            try (var r = p.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalStateException("Chỉ quản lý hoạt động được sao lưu/khôi phục.");
                }
                if (password != null && !PasswordHasher.xacMinh(new String(password), r.getString(1))) {
                    throw new IllegalArgumentException("Mật khẩu quản lý không đúng.");
            
                }}
        }
    }

    /**
     * Xác thực lại mật khẩu quản lý đang đăng nhập.
     */
    public boolean xacThuc(char[] password) throws Exception {
        if (password == null) {
            return false;
        
        }try {
            quyen(actor(), password);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    /**
     * Lấy thư mục sao lưu đã cấu hình hoặc mặc định của SQL Server.
     */
    public String thuMuc() throws Exception {
        String dir = config.thuMuc();
        if (!dir.isBlank()) {
            return dir;
        }
        try (var c = master.mo(); var s = c.createStatement(); var r = s.executeQuery("SELECT CAST(SERVERPROPERTY('InstanceDefaultBackupPath') AS nvarchar(4000))")) {
            if (!r.next() || r.getString(1) == null) {
                throw new IllegalStateException("Hãy cấu hình thư mục sao lưu phía SQL Server.");
            
            }return r.getString(1);
        }
    }

    /**
     * Kiểm tra file là .bak nằm trực tiếp trong thư mục sao lưu.
     */
    public static String kiemTraDuongDan(String dir, String file) {
        if (dir == null || file == null || dir.isBlank() || INVALID_PATH.matcher(dir).find() || INVALID_PATH.matcher(file).find() || dir.contains("..") || file.contains("..") || dir.indexOf('\0') >= 0 || file.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Đường dẫn sao lưu không hợp lệ.");
        }
        String root = dir.replace('\\', '/').replaceAll("/+$", "");
        String path = file.replace('\\', '/');
        boolean windows = root.matches("(?i)^[a-z]:/.*") || root.startsWith("//");
        String compare = windows ? path.toLowerCase(Locale.ROOT) : path;
        String base = windows ? root.toLowerCase(Locale.ROOT) : root;
        if (!compare.startsWith(base + "/") || path.substring(root.length() + 1).contains("/") || !path.toLowerCase(Locale.ROOT).endsWith(".bak")) {
            throw new IllegalArgumentException("Chỉ chọn file .bak trực tiếp trong thư mục sao lưu đã cấu hình.");
        }
        return file;
    }

    /**
     * Tạo đường dẫn file sao lưu mới theo loại.
     */
    private String fileMoi(LoaiSaoLuu loai) throws Exception {
        String dir = thuMuc();
        return kiemTraDuongDan(dir, dir.replaceAll("[\\\\/]+$", "") + "/BClinic_" + loai + "_" + now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")) + "_" + UUID.randomUUID().toString().substring(0, 8) + ".bak");
    }

    /**
     * Chạy lệnh SQL, đọc hết kết quả.
     */
    private void command(Connection c, String sql, String file) throws SQLException {
        try (var p = c.prepareStatement(sql)) {
            p.setQueryTimeout(180);
            if (file != null) {
                p.setString(1, file);
            
            }boolean result = p.execute();
            while (true) {
                if (result) {
                    try (var r = p.getResultSet()) {
                        while (r.next()) {
                            /* tiêu thụ kết quả SQL */ }
                    }
                } else if (p.getUpdateCount() == -1) {
                    break;
                
                }result = p.getMoreResults();
            }
        }
    }

    /**
     * Khóa máy chủ để chỉ một phiên sao lưu hoặc khôi phục chạy.
     */
    private void khoaMayChu(Connection c) throws SQLException {
        try (var p = c.prepareStatement("DECLARE @r int; EXEC @r=sys.sp_getapplock @Resource=?,@LockMode='Exclusive',@LockOwner='Session',@LockTimeout=0; SELECT @r")) {
            p.setString(1, "BClinic:backup:" + db);
            try (var r = p.executeQuery()) {
                if (!r.next() || r.getInt(1) < 0) {
                    throw new SQLException("Một phiên khác đang sao lưu/khôi phục.");
            
                }}
        }
    }

    /**
     * Đọc header file sao lưu và kiểm tra là bản Full của đúng database.
     */
    private ThongTinBanSaoLuu header(Connection c, String file) throws Exception {
        kiemTraDuongDan(thuMuc(), file);
        try (var p = c.prepareStatement("RESTORE HEADERONLY FROM DISK=?")) {
            p.setString(1, file);
            p.setQueryTimeout(180);
            try (var r = p.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalArgumentException("File sao lưu không hợp lệ.");
                }
                var info = new ThongTinBanSaoLuu(r.getString("DatabaseName"), r.getTimestamp("BackupFinishDate").toLocalDateTime(), r.getLong("CompressedBackupSize"), r.getInt("BackupType"), r.getInt("Position"));
                if (!db.equals(info.database()) || info.loai() != 1 || info.viTri() != 1 || r.next()) {
                    throw new IllegalArgumentException("Cần một bản Full backup của đúng database " + db + ".");
                
                }return info;
            }
        }
    }

    /**
     * Đọc thông tin và kiểm tra toàn vẹn file sao lưu.
     */
    public ThongTinBanSaoLuu docThongTin(String file) throws Exception {
        quyen(actor(), null);
        try (var c = master.mo()) {
            var result = header(c, file);
            command(c, "RESTORE VERIFYONLY FROM DISK=? WITH CHECKSUM", file);
            return result;
        }
    }

    /**
     * Lấy lịch sử sao lưu.
     */
    public List<LichSuSaoLuu> lichSu() throws Exception {
        quyen(actor(), null);
        return history.doc();
    }

    /**
     * Lưu thư mục và lịch sao lưu tự động.
     */
    public void luuCauHinh(String dir, AppConfig.LichTuDong lich) throws Exception {
        quyen(actor(), null);
        if (!actor().equals(lich.maTK())) {
            throw new IllegalArgumentException("Sai người cấu hình.");
        
        }config.luu(dir, lich);
    }

    /**
     * Ghi một dòng vào lịch sử sao lưu.
     */
    private void ghi(String loai, String file, long bytes, String ketQua, String tk) throws Exception {
        history.ghi(new LichSuSaoLuu(now(), loai, file, bytes, ketQua, tk));
    }

    /**
     * Ghi nhật ký hệ thống, trả cảnh báo nếu không ghi được.
     */
    private String audit(String tk, String action, String detail) {
        try (var c = data.mo()) {
            c.setAutoCommit(false);
            try {
                try (var s = c.createStatement(); var r = s.executeQuery("SELECT COUNT(*) FROM NhatKyHeThong WITH(UPDLOCK,HOLDLOCK)")) {
                    r.next();
                }
                String actor = tk;
                try (var p = c.prepareStatement("SELECT maTK FROM TaiKhoan WHERE maTK=?")) {
                    p.setString(1, tk);
                    try (var r = p.executeQuery()) {
                        if (!r.next()) {
                            try (var s = c.createStatement(); var row = s.executeQuery("SELECT TOP 1 maTK FROM TaiKhoan WHERE vaiTro='QUANLY' ORDER BY maTK")) {
                                if (!row.next()) {
                                    throw new SQLException("Không có tài khoản ghi nhật ký");
                                
                                }actor = row.getString(1);
                            }
                        }
                    }
                }
                NhatKy.ghi(c, actor, action, "Người thực hiện " + tk + ": " + detail);
                c.commit();
                return "";
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            java.util.logging.Logger.getLogger(BackupDAO.class.getName()).log(java.util.logging.Level.WARNING, "Không ghi được nhật ký DB", e);
            return "Nhật ký DB chưa ghi được; xem lịch sử ngoài DB.";
        }
    }

    /**
     * Sao lưu database ra file mới rồi kiểm tra và ghi lịch sử.
     */
    private String backup(Connection c, LoaiSaoLuu loai, String tk) throws Exception {
        String file = fileMoi(loai);
        try {
            String sql = "DECLARE @path nvarchar(4000)=?; IF CONVERT(int,SERVERPROPERTY('EngineEdition'))=4 "
                    + "BACKUP DATABASE [" + db + "] TO DISK=@path WITH COPY_ONLY,CHECKSUM,INIT,STATS=10; ELSE "
                    + "BACKUP DATABASE [" + db + "] TO DISK=@path WITH COPY_ONLY,CHECKSUM,INIT,COMPRESSION,STATS=10;";
            command(c, sql, file);
            command(c, "RESTORE VERIFYONLY FROM DISK=? WITH CHECKSUM", file);
            var h = header(c, file);
            ghi(loai.name(), file, h.kichThuoc(), "THANH_CONG", tk);
            audit(tk, "SAO_LUU", loai + " thành công: " + file);
            return file;
        } catch (Exception e) {
            try {
                ghi(loai.name(), file, 0, "THAT_BAI", tk);
                audit(tk, "SAO_LUU", "Thất bại: " + file);
            } catch (Exception log) {
                e.addSuppressed(log);
            }
            throw new IllegalStateException("Sao lưu không hoàn tất. Kiểm tra quyền SQL Server và thư mục máy chủ. " + e.getMessage(), e);
        }
    }

    /**
     * Sao lưu thủ công loại Full.
     */
    public String backup(LoaiSaoLuu loai) throws Exception {
        if (loai != LoaiSaoLuu.FULL) {
            throw new IllegalArgumentException("Chỉ sao lưu thủ công FULL.");
        
        }return runBackup(loai, actor());
    }

    /**
     * Sao lưu tự động cho tài khoản chỉ định.
     */
    public String backupTuDong(String tk) throws Exception {
        return runBackup(LoaiSaoLuu.AUTO, tk);
    }

    /**
     * Chạy sao lưu có khóa và kiểm tra quyền.
     */
    private String runBackup(LoaiSaoLuu loai, String tk) throws Exception {
        if (!LOCK.tryLock()) {
            throw new IllegalStateException("Đang có thao tác sao lưu/khôi phục.");
        }
        try {
            quyen(tk, null);
            try (var c = master.mo()) {
                c.setAutoCommit(true);
                khoaMayChu(c);
                return backup(c, loai, tk);
            }
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Khôi phục database từ file, tạo bản an toàn trước.
     */
    public KetQuaKhoiPhuc restore(String file, char[] password) throws Exception {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Cần nhập lại mật khẩu quản lý.");
        }
        String tk = actor();
        if (!LOCK.tryLock()) {
            Arrays.fill(password, '\0');
            throw new IllegalStateException("Đang có thao tác sao lưu/khôi phục.");
        }
        String pre = "";
        boolean restored = false;
        try {
            quyen(tk, password);
            try (var c = master.mo()) {
                c.setAutoCommit(true);
                khoaMayChu(c);
                header(c, file);
                command(c, "RESTORE VERIFYONLY FROM DISK=? WITH CHECKSUM", file);
                // Tạo bản an toàn thành công rồi mới đóng pool/thay DB.
                pre = backup(c, LoaiSaoLuu.PRE_RESTORE, tk);
                try (var pause = baoTri.batDau()) {
                    Exception failure = null;
                    try {
                        command(c, "ALTER DATABASE [" + db + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE", null);
                        command(c, "RESTORE DATABASE [" + db + "] FROM DISK=? WITH REPLACE,CHECKSUM,RECOVERY,STATS=10", file);
                        restored = true;
                    } catch (Exception e) {
                        failure = e;
                        throw e;
                    } finally {
                        try {
                            command(c, "ALTER DATABASE [" + db + "] SET MULTI_USER WITH ROLLBACK IMMEDIATE", null);
                        } catch (Exception e) {
                            if (failure != null) {
                                failure.addSuppressed(e); 
                            }else {
                                throw e;
                        
                            }}
                    }
                }
            }
            String warning = audit(tk, "KHOI_PHUC", "Thành công từ " + file + "; bản an toàn " + pre);
            try {
                ghi("RESTORE", file, 0, "THANH_CONG", tk);
            } catch (Exception e) {
                warning += " Không ghi được file lịch sử sau khôi phục.";
            }
            return new KetQuaKhoiPhuc(pre, warning);
        } catch (Exception e) {
            try {
                ghi("RESTORE", file, 0, restored ? "DA_RESTORE_CAN_KIEM_TRA" : "THAT_BAI", tk);
                audit(tk, "KHOI_PHUC", "Lỗi; bản an toàn: " + pre);
            } catch (Exception log) {
                e.addSuppressed(log);
            }
            if (restored) {
                return new KetQuaKhoiPhuc(pre, "DB đã khôi phục nhưng cần kiểm tra kết nối/MULTI_USER: " + e.getMessage());
            }
            throw new IllegalStateException("Khôi phục không thành công. Bản dữ liệu an toàn: " + (pre.isEmpty() ? "chưa tạo (DB chưa bị thay)" : pre) + ". " + e.getMessage(), e);
        } finally {
            Arrays.fill(password, '\0');
            LOCK.unlock();
        }
    }

    /**
     * Xóa các bản AUTO cũ vượt số lượng giữ lại, không quét thư mục.
     */
    public void donAuto(int keep) throws Exception {
        if (keep < 1) {
            throw new IllegalArgumentException("Số bản giữ lại phải dương.");
        }
        String tk = config.lich().maTK();
        quyen(tk.isBlank() ? actor() : tk, null);
        if (!LOCK.tryLock()) {
            return;
        }
        try (var server = master.mo()) {
            server.setAutoCommit(true);
            khoaMayChu(server);
            String dir = thuMuc();
            var files = history.doc().stream().filter(r -> r.getLoai().equals("AUTO") && r.getKetQua().equals("THANH_CONG"))
                    .map(LichSuSaoLuu::getDuongDan).distinct().filter(f -> {
                try {
                    kiemTraDuongDan(dir, f);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }).toList();
            for (int i = keep; i < files.size(); i++) {
                String file = files.get(i);
                String name = file.replace('\\', '/');
                name = name.substring(name.lastIndexOf('/') + 1);
                if (!name.matches("BClinic_AUTO_\\d{8}_\\d{6}_\\d{3}_[a-f0-9]{8}\\.bak")) {
                    continue;
                }
                command(server, "EXEC master.sys.xp_delete_files ?", file);
            }
        } finally {
            LOCK.unlock();
        }
    }
}
