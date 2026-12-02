package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.LoaiDichVu;
import com.quanlynhakhoa.entity.enums.MucThue;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Quản lý danh mục dịch vụ; chỉ Quản lý được thêm, sửa, ngừng.
 */
public class DichVuDAO {

    private static final String SQL_SELECT = """
            SELECT dv.maDV, dv.tenDV, dv.donGia, dv.thoiLuong, dv.loTrinhDichVu, dv.trangThai, dv.theoRang, dv.nhieuBuoi,
                   ldv.maLoaiDV, ldv.tenLoaiDV, ldv.mucThueGTGT, ldv.loaiGTGT
            FROM DichVu dv
            LEFT JOIN LoaiDichVu ldv ON ldv.maLoaiDV = dv.maLoaiDV
            """;

    /**
     * Lấy tất cả dịch vụ.
     */
    public List<DichVu> layTatCa() {
        return timKiem("", false);
    }

    /**
     * Tìm dịch vụ theo tên hoặc mã, có thể chỉ lấy dịch vụ đang hoạt động.
     */
    public List<DichVu> timKiem(String ten, boolean chiDangHoatDong) {
        return timKiem(ten, chiDangHoatDong ? Boolean.TRUE : null, null);
    }

    /**
     * Tìm dịch vụ theo tên hoặc mã, lọc trạng thái và mức thuế.
     */
    public List<DichVu> timKiem(String tuKhoa, Boolean trangThai, MucThue mucThue) {
        StringBuilder sql = new StringBuilder(SQL_SELECT)
                .append(" WHERE (dv.tenDV LIKE ? ESCAPE '\\' OR dv.maDV LIKE ? ESCAPE '\\')");
        List<Object> thamSo = new ArrayList<>();
        String mau = mauTimKiem(tuKhoa);
        thamSo.add(mau);
        thamSo.add(mau);
        // Chỉ ghép đoạn SQL cố định; giá trị lọc luôn đi qua tham số.
        if (trangThai != null) {
            sql.append(" AND dv.trangThai=?");
            thamSo.add(trangThai);
        }
        if (mucThue != null) {
            sql.append(" AND ldv.mucThueGTGT=?");
            thamSo.add(LoaiDichVuDAO.thue(mucThue));
        }
        // Sắp theo mã để dịch vụ đã ngừng nằm đúng vị trí, không bị dồn xuống trang cuối khi xem "Tất cả".
        sql.append(" ORDER BY dv.maDV");
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return JdbcHelper.query(c, sql.toString(), this::mapRow, thamSo.toArray());
        });
    }

    /**
     * Tạo mẫu LIKE coi %, _, [ là ký tự thường.
     */
    private static String mauTimKiem(String tuKhoa) {
        String text = tuKhoa == null ? "" : tuKhoa.trim();
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_").replace("[", "\\[") + "%";
    }

    /**
     * Lấy mã các dịch vụ đang cung cấp dùng nhiều nhất trong số ngày gần đây.
     */
    public List<String> layMaPhoBien(int soNgay, int gioiHan) {
        if (soNgay < 1 || gioiHan < 1 || gioiHan > 50) {
            throw new BusinessException("Khoảng ngày hoặc số dịch vụ gợi ý không hợp lệ.");
        }
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return JdbcHelper.query(c, """
                    SELECT TOP (?) ct.maDV
                    FROM ChiTietPhieuKham ct
                    JOIN PhieuKham pk ON pk.maPK = ct.maPK
                    JOIN DichVu dv ON dv.maDV = ct.maDV
                    WHERE pk.trangThai = 'HOAN_TAT' AND dv.trangThai = 1
                      AND COALESCE(pk.ngayHoanTat, pk.ngayLap) >= ?
                    GROUP BY ct.maDV
                    ORDER BY COUNT(DISTINCT ct.maPK) DESC, ct.maDV
                    """, r -> r.getString(1), gioiHan,
                    java.time.LocalDate.now().minusDays(soNgay).atStartOfDay());
        });
    }

    /**
     * Lấy dịch vụ theo mã.
     */
    public DichVu layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return layTheoMa(c, ma);
        });
    }

    /**
     * Lấy dịch vụ theo mã trên kết nối có sẵn.
     */
    DichVu layTheoMa(Connection c, String ma) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE dv.maDV=?", this::mapRow, ma);
    }

    /**
     * Thêm dịch vụ mới, chỉ Quản lý.
     */
    public boolean them(DichVu dv) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            kiemTraDuLieu(dv);
            MaSinh.khoa(c, "BClinic:lich");
            MaSinh.khoa(c, "BClinic:dich-vu");

            kiemTraTenKhongTrung(c, dv.getTenDV(), null, "Dịch vụ đã tồn tại. Vui lòng đổi tên dịch vụ.");
            LoaiDichVu loai = new LoaiDichVuDAO().layHoacTao(c, dv.getLoaiDichVu());

            String ma = MaSinh.maMoi(c, MaSinh.Bang.DICH_VU, null);
            int rows = JdbcHelper.update(c, "INSERT INTO DichVu(maDV,tenDV,maLoaiDV,donGia,thoiLuong,"
                    + "loTrinhDichVu,trangThai,theoRang,nhieuBuoi) VALUES(?,?,?,?,?,?,1,?,?)",
                    ma, dv.getTenDV(), loai.getMaLoaiDV(), dv.getDonGia(),
                    dv.getThoiLuong(), dv.getLoTrinhDichVu(), dv.isTheoRang(), dv.isNhieuBuoi());
            if (rows == 1) {
                dv.setMaDV(ma);
                dv.setTrangThai(true);
                dv.setLoaiDichVu(loai);
                NhatKy.ghi(c, "THEM_DICH_VU", ma);
            }
            return rows == 1;
        });
    }

    /**
     * Cập nhật dịch vụ đang hoạt động, chỉ Quản lý; lỗi nếu không đổi gì hoặc
     * trùng tên.
     */
    public boolean capNhat(DichVu dv) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            kiemTraDuLieu(dv);
            yeuCau(dv.getMaDV() != null, "Chưa chọn dịch vụ cần cập nhật.");
            MaSinh.khoa(c, "BClinic:lich");
            MaSinh.khoa(c, "BClinic:dich-vu");

            DichVu cu = layTheoMa(c, dv.getMaDV());
            yeuCau(cu != null, "Dịch vụ không tồn tại.");
            yeuCau(cu.isTrangThai(),
                    "Dịch vụ đã ngừng cung cấp. Hãy mở lại cung cấp trước khi cập nhật.");

            String thayDoi = moTaThayDoi(cu, dv);
            yeuCau(!thayDoi.isEmpty(), "Không có thay đổi để lưu.");

            if (cu.getThoiLuong() != dv.getThoiLuong()) {
                yeuCau(!conLichHenChuaXuLy(c, dv.getMaDV()),
                        "Dịch vụ còn lịch hẹn đã đặt hoặc đang khám. Cần xử lý các lịch hẹn đó trước khi đổi thời lượng.");
            }
            kiemTraTenKhongTrung(c, dv.getTenDV(), dv.getMaDV(), "Tên dịch vụ đã tồn tại.");
            LoaiDichVu loai = new LoaiDichVuDAO().layHoacTao(c, dv.getLoaiDichVu());

            int rows = JdbcHelper.update(c, "UPDATE DichVu SET tenDV=?,maLoaiDV=?,donGia=?,thoiLuong=?,"
                    + "loTrinhDichVu=?,theoRang=?,nhieuBuoi=? WHERE maDV=? AND trangThai=1",
                    dv.getTenDV(), loai.getMaLoaiDV(), dv.getDonGia(),
                    dv.getThoiLuong(), dv.getLoTrinhDichVu(), dv.isTheoRang(), dv.isNhieuBuoi(), dv.getMaDV());
            if (rows == 1) {
                dv.setTrangThai(true);
                dv.setLoaiDichVu(loai);
                NhatKy.ghi(c, "CAP_NHAT_DICH_VU", dv.getMaDV() + ": " + thayDoi);
            }
            return rows == 1;
        });
    }

    /**
     * Kiểm tra dữ liệu dịch vụ hợp lệ theo entity.
     */
    private static void kiemTraDuLieu(DichVu dv) {
        new DichVu(dv.getMaDV(), dv.getTenDV(), dv.getDonGia(), dv.getThoiLuong(),
                dv.getLoTrinhDichVu(), true, dv.getLoaiDichVu());
    }

    /**
     * Kiểm tra tên không trùng dịch vụ đang hoạt động khác, có khóa chống ghi
     * trùng.
     */
    private static void kiemTraTenKhongTrung(Connection c, String ten, String maBoQua, String thongBao)
            throws SQLException {
        yeuCau(!JdbcHelper.exists(c,
                "SELECT 1 FROM DichVu WITH(UPDLOCK,HOLDLOCK) WHERE trangThai=1 AND tenDV=? AND maDV<>?",
                ten, maBoQua == null ? "" : maBoQua), thongBao);
    }

    /**
     * Kiểm tra còn lịch hẹn đã đặt hoặc đang khám dùng dịch vụ.
     */
    private static boolean conLichHenChuaXuLy(Connection c, String maDV) throws SQLException {
        return JdbcHelper.exists(c, "SELECT 1 FROM LichHen WHERE maDV=? AND trangThai IN('DA_DAT','DA_DEN')",
                maDV);
    }

    /**
     * Mô tả các trường thay đổi giữa bản cũ và mới; rỗng nếu không đổi, không
     * truy cập DB.
     */
    public static String moTaThayDoi(DichVu cu, DichVu moi) {
        List<String> doi = new ArrayList<>();
        if (!cu.getTenDV().equals(moi.getTenDV())) {
            doi.add("tên '" + cu.getTenDV() + "' -> '" + moi.getTenDV() + "'");
        }
        if (cu.getDonGia().compareTo(moi.getDonGia()) != 0) {
            // stripTrailingZeros để ghi "300000" thay vì "300000.0".
            doi.add("đơn giá " + cu.getDonGia().stripTrailingZeros().toPlainString()
                    + " -> " + moi.getDonGia().stripTrailingZeros().toPlainString());
        }
        if (cu.getThoiLuong() != moi.getThoiLuong()) {
            doi.add("thời lượng " + cu.getThoiLuong() + " -> " + moi.getThoiLuong() + " phút");
        }
        if (!cu.getLoaiDichVu().getTenLoaiDV().equals(moi.getLoaiDichVu().getTenLoaiDV())) {
            doi.add("phân loại '" + cu.getLoaiDichVu().getTenLoaiDV() + "' -> '"
                    + moi.getLoaiDichVu().getTenLoaiDV() + "'");
        }
        if (cu.isNhieuBuoi() != moi.isNhieuBuoi()) {
            doi.add(moi.isNhieuBuoi() ? "bật điều trị nhiều buổi" : "tắt điều trị nhiều buổi");
        }
        if (cu.isTheoRang() != moi.isTheoRang()) {
            doi.add(moi.isTheoRang() ? "bật làm theo từng răng" : "tắt làm theo từng răng");
        }
        return String.join("; ", doi);
    }

    /**
     * Ngừng cung cấp dịch vụ, chỉ Quản lý; lỗi nếu còn lịch hẹn chưa xử lý.
     */
    public boolean ngungCungCap(String ma) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            // Khóa "lịch" trước để không ai đặt lịch hẹn mới cho dịch vụ này trong lúc đang ngừng.
            MaSinh.khoa(c, "BClinic:lich");
            MaSinh.khoa(c, "BClinic:dich-vu");
            DichVu dv = layTheoMa(c, ma);
            yeuCau(dv != null, "Dịch vụ không tồn tại.");
            yeuCau(dv.isTrangThai(), "Dịch vụ " + ma + " đã ngừng cung cấp từ trước.");
            // Ràng buộc nhóm giữ (Q2): còn lịch đã đặt / khách đã đến thì phải xử lý lịch trước,
            // tránh lịch hẹn treo với một dịch vụ không còn cung cấp.
            yeuCau(!conLichHenChuaXuLy(c, ma),
                    "Dịch vụ còn lịch hẹn đã đặt hoặc đang khám. Cần xử lý các lịch hẹn đó trước khi ngừng cung cấp.");
            boolean ok = JdbcHelper.update(c, "UPDATE DichVu SET trangThai=0 WHERE maDV=? AND trangThai=1", ma) == 1;
            if (ok) {
                NhatKy.ghi(c, "NGUNG_DICH_VU", ma + ": " + dv.getTenDV());
            }
            return ok;
        });
    }

    /**
     * Mở lại cung cấp dịch vụ, chỉ Quản lý; lỗi nếu trùng tên.
     */
    public boolean moLaiCungCap(String ma) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            MaSinh.khoa(c, "BClinic:dich-vu");
            DichVu dv = layTheoMa(c, ma);
            yeuCau(dv != null, "Dịch vụ không tồn tại.");
            yeuCau(!dv.isTrangThai(), "Dịch vụ " + ma + " đang cung cấp.");
            kiemTraTenKhongTrung(c, dv.getTenDV(), ma, "Đã có dịch vụ khác đang cung cấp tên \""
                    + dv.getTenDV() + "\". Đổi tên hoặc ngừng dịch vụ đó trước khi mở lại.");
            boolean ok = JdbcHelper.update(c, "UPDATE DichVu SET trangThai=1 WHERE maDV=? AND trangThai=0", ma) == 1;
            if (ok) {
                NhatKy.ghi(c, "MO_LAI_DICH_VU", ma + ": " + dv.getTenDV());
            }
            return ok;
        });
    }

    /**
     * Xóa dịch vụ, thực chất là ngừng cung cấp, không xóa cứng.
     */
    public boolean xoa(String ma) {
        return ngungCungCap(ma);
    }

    /**
     * Chuyển một dòng kết quả thành dịch vụ.
     */
    private DichVu mapRow(ResultSet r) throws SQLException {
        LoaiDichVu loai = null;
        if (r.getString("maLoaiDV") != null) {
            loai = new LoaiDichVu(
                    r.getString("maLoaiDV"),
                    r.getString("tenLoaiDV"),
                    mucThue(r.getInt("mucThueGTGT")));
            loai.setLoaiGTGT(com.quanlynhakhoa.entity.enums.LoaiGTGT.valueOf(r.getString("loaiGTGT")));
        }
        DichVu dv = new DichVu(
                r.getString("maDV"),
                r.getString("tenDV"),
                r.getBigDecimal("donGia"),
                r.getInt("thoiLuong"),
                r.getString("loTrinhDichVu"),
                r.getBoolean("trangThai"),
                loai);
        dv.setTheoRang(r.getBoolean("theoRang"));
        dv.setNhieuBuoi(r.getBoolean("nhieuBuoi"));
        return dv;
    }

    /**
     * Đổi số thuế thành mức thuế GTGT.
     */
    private static com.quanlynhakhoa.entity.enums.MucThue mucThue(int value) {
        return switch (value) {
            case 0 ->
                com.quanlynhakhoa.entity.enums.MucThue.THUE_0;
            case 5 ->
                com.quanlynhakhoa.entity.enums.MucThue.THUE_5;
            case 10 ->
                com.quanlynhakhoa.entity.enums.MucThue.THUE_10;
            default ->
                throw new BusinessException("Mức thuế GTGT không hợp lệ: " + value);
        };
    }

    /**
     * Báo lỗi nghiệp vụ khi điều kiện sai.
     */
    private static void yeuCau(boolean dieuKien, String message) {
        if (!dieuKien) {
            throw new BusinessException(message);
        }
    }

    /**
     * Thuế và giá sau thuế để xem trước một đơn giá.
     */
    public record GiaXemTruoc(BigDecimal tienThue, BigDecimal sauThue) {

    }

    /**
     * Tính thuế và giá sau thuế của một đơn giá.
     */
    public static GiaXemTruoc tinhGia(BigDecimal donGia, MucThue mucThue) {
        BigDecimal thue = ChiTietPhieuKhamDAO.tinhTienThue(donGia,
                BigDecimal.valueOf(LoaiDichVuDAO.thue(mucThue)));
        return new GiaXemTruoc(thue, donGia.add(thue));
    }
}
