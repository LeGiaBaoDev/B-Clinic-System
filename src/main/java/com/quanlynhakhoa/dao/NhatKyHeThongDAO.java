package com.quanlynhakhoa.dao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.NhatKyHeThong;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Ghi và tra cứu nhật ký hệ thống; chỉ Quản lý xem.
 */
public class NhatKyHeThongDAO {

    /**
     * Loại bản sao lưu.
     */
    public enum LoaiSaoLuu {
        FULL, AUTO, PRE_RESTORE
    }

    /**
     * Một dòng lịch sử sao lưu đọc từ file ngoài DB.
     */
    public static final class LichSuSaoLuu {

        private final LocalDateTime thoiGian;
        private final String loai, duongDan, ketQua, nguoiThucHien;
        private final long kichThuoc;

        public LichSuSaoLuu(LocalDateTime thoiGian, String loai, String duongDan, long kichThuoc, String ketQua, String nguoiThucHien) {
            this.thoiGian = Objects.requireNonNull(thoiGian);
            this.loai = Objects.requireNonNull(loai);
            this.duongDan = Objects.requireNonNull(duongDan);
            this.kichThuoc = kichThuoc;
            this.ketQua = Objects.requireNonNull(ketQua);
            this.nguoiThucHien = Objects.requireNonNull(nguoiThucHien);
        }

        public LocalDateTime getThoiGian() {
            return thoiGian;
        }

        public String getLoai() {
            return loai;
        }

        public String getDuongDan() {
            return duongDan;
        }

        public long getKichThuoc() {
            return kichThuoc;
        }

        public String getKetQua() {
            return ketQua;
        }

        public String getNguoiThucHien() {
            return nguoiThucHien;
        }
    }

    /**
     * Đọc và ghi file CSV lịch sử sao lưu.
     */
    public static final class LichSuSaoLuuFile {

        private final Path file;

        /**
         * Tạo đối tượng đọc ghi file lịch sử.
         */
        public LichSuSaoLuuFile(Path file) {
            this.file = file;
        }

        /**
         * Thêm một dòng vào file lịch sử.
         */
        public synchronized void ghi(LichSuSaoLuu row) throws IOException {
            Files.createDirectories(file.toAbsolutePath().getParent());
            String line = String.join(",", List.of(row.getThoiGian().toString(), row.getLoai(), row.getDuongDan(), Long.toString(row.getKichThuoc()), row.getKetQua(), row.getNguoiThucHien()).stream().map(LichSuSaoLuuFile::quote).toList()) + System.lineSeparator();
            Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }

        /**
         * Bao giá trị trong dấu ngoặc kép cho CSV.
         */
        private static String quote(String s) {
            return "\"" + s.replace("\r", " ").replace("\n", " ").replace("\"", "\"\"") + "\"";
        }

        /**
         * Đọc toàn bộ lịch sử, mới nhất trước.
         */
        public synchronized List<LichSuSaoLuu> doc() throws IOException {
            if (!Files.exists(file)) {
                return List.of();
            
            }var rows = new ArrayList<LichSuSaoLuu>();
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                var fields = new ArrayList<String>();
                var part = new StringBuilder();
                boolean quoted = false;
                for (int i = 0; i < line.length(); i++) {
                    char ch = line.charAt(i);
                    if (ch == '"') {
                        if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                            part.append('"');
                            i++;
                        } else {
                            quoted = !quoted;
                    
                        }} else if (ch == ',' && !quoted) {
                        fields.add(part.toString());
                        part.setLength(0);
                    } else {
                        part.append(ch);
                
                    }}
                fields.add(part.toString());
                if (quoted || fields.size() != 6) {
                    throw new IOException("Lịch sử sao lưu bị lỗi định dạng.");
                }
                try {
                    rows.add(new LichSuSaoLuu(LocalDateTime.parse(fields.get(0)), fields.get(1), fields.get(2), Long.parseLong(fields.get(3)), fields.get(4), fields.get(5)));
                } catch (RuntimeException e) {
                    throw new IOException("Lịch sử sao lưu không hợp lệ", e);
                }
            }
            Collections.reverse(rows);
            return rows;
        }
    }

    private static final String SQL_SELECT = """
            SELECT maNhatKy, thoiDiem, hanhDong, noiDungThayDoi, maTK
            FROM NhatKyHeThong
            """;

    /**
     * Ghi một dòng nhật ký cho người đang đăng nhập.
     */
    public void ghi(String hanhDong, String noiDung) {
        yeuCau(hanhDong != null && !hanhDong.isBlank() && hanhDong.length() <= 100,
                "Hành động nhật ký không hợp lệ.");
        JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c);
            NhatKy.ghi(c, hanhDong, noiDung);
            return null;
        });
    }

    /**
     * Lấy toàn bộ nhật ký.
     */
    public List<NhatKyHeThong> layTatCa() {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return JdbcHelper.query(c, SQL_SELECT + " ORDER BY thoiDiem DESC, maNhatKy DESC",
                    r -> mapRow(c, r));
        });
    }

    /**
     * Tìm nhật ký theo khoảng ngày và tài khoản.
     */
    public List<NhatKyHeThong> timKiem(LocalDate tu, LocalDate den, String maTK) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return JdbcHelper.query(c, SQL_SELECT
                    + " WHERE thoiDiem>=? AND thoiDiem<? AND (? IS NULL OR maTK=?)"
                    + " ORDER BY thoiDiem DESC",
                    r -> mapRow(c, r), tu.atStartOfDay(), den.plusDays(1).atStartOfDay(),
                    maTK, maTK);
        });
    }

    /**
     * Chuyển một dòng kết quả thành nhật ký.
     */
    private NhatKyHeThong mapRow(Connection c, ResultSet r) throws SQLException {
        return new NhatKyHeThong(
                r.getString("maNhatKy"),
                r.getObject("thoiDiem", LocalDateTime.class),
                r.getString("hanhDong"),
                r.getString("noiDungThayDoi"),
                new TaiKhoanDAO().layTheoMa(c, r.getString("maTK")));
    }

    /**
     * Kiểm tra khoảng ngày hợp lệ.
     */
    private static void khoangNgay(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null && !den.isBefore(tu), "Khoảng ngày không hợp lệ.");
    }

    /**
     * Báo lỗi nghiệp vụ khi điều kiện sai.
     */
    private static void yeuCau(boolean dieuKien, String message) {
        if (!dieuKien) {
            throw new BusinessException(message);
        }
    }
}
