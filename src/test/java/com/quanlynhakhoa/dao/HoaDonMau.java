package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Dựng và dọn hóa đơn mẫu cho test DAO theo cấu trúc từ V4: hóa đơn giữ bản chụp khách hàng, dòng dịch vụ
 * nằm ở {@code ChiTietHoaDon}, tiền thu nằm ở {@code PhieuThu}. Các tổng và trạng thái do trigger tính.
 * Chỉ dùng trên database test.
 */
public final class HoaDonMau {

    private HoaDonMau() {
    }

    /** Hóa đơn chưa thanh toán, đủ bản chụp khách hàng và mọi dòng dịch vụ của phiếu khám. */
    public static void lap(Connection c, String maHD, String maPK, LocalDateTime ngayLap) throws SQLException {
        JdbcHelper.update(c, "INSERT INTO HoaDon(maHD,maPK,ngayLap,maKH,tenKhachHang,sdtKhachHang,diaChiKhachHang)"
                + " SELECT ?,p.maPK,?,k.maKH,k.tenKH,k.sdt,k.diaChi FROM PhieuKham p"
                + " JOIN HoSoBenhAn h ON h.maHSBA=p.maHSBA JOIN KhachHang k ON k.maKH=h.maKH WHERE p.maPK=?",
                maHD, ngayLap, maPK);
        new ChiTietHoaDonDAO().them(c, maHD, maPK);
    }

    /**
     * Giảm {@code soTien} bằng voucher, chia xuống các dòng theo tỷ lệ tiền hàng chưa thuế (lũy kế nên tổng
     * khớp đúng số giảm) rồi tính lại thuế sau giảm. Phải gọi trước lần thu đầu tiên.
     */
    public static void giamGia(Connection c, String maHD, String maVoucher, BigDecimal soTien) throws SQLException {
        JdbcHelper.update(c, "INSERT INTO VoucherDichVu(maVoucher,maDV)"
                + " SELECT DISTINCT ?,d.maDV FROM ChiTietHoaDon d WHERE d.maHD=? AND NOT EXISTS("
                + "SELECT 1 FROM VoucherDichVu m WHERE m.maVoucher=? AND m.maDV=d.maDV)",
                maVoucher, maHD, maVoucher);
        JdbcHelper.update(c, "WITH Dong AS (SELECT maCTHD,tienHang,thueSuatGTGT,"
                + " SUM(tienHang) OVER() AS tong,"
                + " SUM(tienHang) OVER(ORDER BY maCTHD ROWS UNBOUNDED PRECEDING) AS luyKe"
                + " FROM ChiTietHoaDon WHERE maHD=?), Giam AS (SELECT maCTHD,thueSuatGTGT,tienHang,"
                + " CAST(ROUND(CAST(? AS DECIMAL(18,2))*luyKe/tong,2)"
                + " -ROUND(CAST(? AS DECIMAL(18,2))*(luyKe-tienHang)/tong,2) AS DECIMAL(18,2)) AS giam FROM Dong)"
                + " UPDATE d SET maVoucher=v.maVoucher,tenKhuyenMai=v.tenVoucher,loaiGiam=v.loaiGiam,"
                + " giaTriGiam=v.giaGiam,tienGiam=g.giam,"
                + " tienGTGT=CASE WHEN d.thueSuatGTGT IS NULL THEN 0"
                + "   WHEN d.phienBanCongThuc=1 THEN ROUND(d.tienHang*d.thueSuatGTGT/100,0)"
                + "   ELSE ROUND((d.tienHang-g.giam)*d.thueSuatGTGT/100,0) END,"
                + " thanhTien=d.tienHang-g.giam+CASE WHEN d.thueSuatGTGT IS NULL THEN 0"
                + "   WHEN d.phienBanCongThuc=1 THEN ROUND(d.tienHang*d.thueSuatGTGT/100,0)"
                + "   ELSE ROUND((d.tienHang-g.giam)*d.thueSuatGTGT/100,0) END"
                + " FROM ChiTietHoaDon d JOIN Giam g ON g.maCTHD=d.maCTHD JOIN Voucher v ON v.maVoucher=?",
                maHD, soTien, soTien, maVoucher);
    }

    /** Thu đủ một lần; trigger tự đánh dấu hóa đơn đã thanh toán theo ngày và hình thức của phiếu thu. */
    public static void thuDu(Connection c, String maHD, String maNV, String hinhThuc, LocalDateTime ngayThu)
            throws SQLException {
        JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='HOAN_TAT' WHERE trangThai<>'HOAN_TAT'"
                + " AND maPK=(SELECT maPK FROM HoaDon WHERE maHD=?)", maHD);
        JdbcHelper.update(c, "INSERT INTO PhieuThu(maPT,maHD,ngayThu,soTienThu,hinhThucThanhToan,maNVThu,khoaYeuCau)"
                + " SELECT ?,maHD,?,tongThanhToan,?,?,? FROM HoaDon WHERE maHD=?",
                "PT" + maHD.substring(2), ngayThu, hinhThuc, maNV, "test:" + maHD, maHD);
    }

    /**
     * Xóa phiếu thu, dòng hóa đơn, hóa đơn rồi phiếu khám. Tạm tắt các trigger khóa dữ liệu đã thu tiền hoặc
     * đã hoàn tất, và luôn bật lại.
     */
    public static void don(Connection c, String maPK) throws SQLException {
        String[][] trigger = {
            {"trg_PT_ThuNhieuLan", "PhieuThu"},
            {"trg_CTHD_DongBoTong", "ChiTietHoaDon"},
            {"trg_KhoaChiTietPhieuKham", "ChiTietPhieuKham"},
            {"trg_KhoaDuLieuPhieuKhamHoanTat", "PhieuKham"}};
        try {
            for (String[] t : trigger) {
                JdbcHelper.update(c, "DISABLE TRIGGER " + t[0] + " ON " + t[1]);
            }
            JdbcHelper.update(c, "DELETE FROM PhieuThu WHERE maHD IN(SELECT maHD FROM HoaDon WHERE maPK=?)", maPK);
            JdbcHelper.update(c, "DELETE FROM ChiTietHoaDon WHERE maPK=?", maPK);
            JdbcHelper.update(c, "DELETE FROM HoaDon WHERE maPK=?", maPK);
            JdbcHelper.update(c, "DELETE FROM PhieuKham WHERE maPK=?", maPK); // chi tiết phiếu xóa theo (cascade)
        } finally {
            for (String[] t : trigger) {
                JdbcHelper.update(c, "ENABLE TRIGGER " + t[0] + " ON " + t[1]);
            }
        }
    }
}
