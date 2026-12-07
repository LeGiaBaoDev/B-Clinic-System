package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.ChiTietHoaDon;
import com.quanlynhakhoa.entity.enums.LoaiGTGT;

/**
 * Dòng hóa đơn là bản chụp dịch vụ tại lúc lập; chỉ được tạo cùng hóa đơn.
 */
public class ChiTietHoaDonDAO {

    /**
     * Chụp mọi dòng điều trị của phiếu khám vào hóa đơn.
     */
    void them(Connection c, String maHD, String maPK) throws SQLException {
        JdbcHelper.update(c, """
                INSERT ChiTietHoaDon(maHD,maPK,maCTPK,maDV,tenDichVu,donViTinh,soLuong,donGia,
                    loaiGTGT,thueSuatGTGT,tienHang,tienGTGT,tienGiam,thanhTien,phienBanCongThuc)
                SELECT ?,ct.maPK,ct.maCTPK,ct.maDV,
                    LEFT(d.tenDV+CASE WHEN ct.rangSo IS NULL THEN N'' ELSE N' (R'+REPLACE(ct.rangSo,N',',N', ')+N')' END,150),ct.donViTinh,ct.soLuong,ct.donGia,
                    ct.loaiGTGT,CASE WHEN ct.loaiGTGT=N'KHONG_CHIU_THUE' THEN NULL ELSE ct.mucThueGTGT END,
                    ct.thanhTien,ROUND(ct.thanhTien*ct.mucThueGTGT/100,0),0,
                    ct.thanhTien+ROUND(ct.thanhTien*ct.mucThueGTGT/100,0),2
                FROM ChiTietPhieuKham ct JOIN DichVu d ON d.maDV=ct.maDV WHERE ct.maPK=?
                """, maHD, maPK);
    }

    /**
     * Lấy các dòng đã chụp của hóa đơn.
     */
    public static List<HoaDonDAO.DongHoaDon> layDong(Connection c, String maHD) throws SQLException {
        return JdbcHelper.query(c, """
                SELECT maCTHD,maDV,tenDichVu,donViTinh,soLuong,donGia,thueSuatGTGT,
                       tienHang,tienGiam,tienGTGT,thanhTien,maVoucher,tenKhuyenMai,phienBanCongThuc
                FROM ChiTietHoaDon WHERE maHD=? ORDER BY maCTHD
                """, r -> new HoaDonDAO.DongHoaDon(
                r.getInt("maCTHD"), r.getString("maDV"), r.getString("tenDichVu"),
                r.getString("donViTinh"), r.getInt("soLuong"), r.getBigDecimal("donGia"),
                r.getBigDecimal("thueSuatGTGT"), r.getBigDecimal("tienHang"),
                r.getBigDecimal("tienGiam"), r.getBigDecimal("tienGTGT"),
                r.getBigDecimal("thanhTien"), r.getString("maVoucher"),
                r.getString("tenKhuyenMai"), r.getInt("phienBanCongThuc")), maHD);
    }

    /**
     * Tính tiền hàng của dòng trước giảm giá và thuế.
     */
    public static BigDecimal tinhTienHang(ChiTietHoaDon dong) {
        return ChiTietPhieuKhamDAO.tinhThanhTien(dong.getDonGia(), dong.getSoLuong()).setScale(2);
    }

    /**
     * Tính thuế GTGT của dòng sau khi trừ giảm giá.
     */
    public static BigDecimal tinhTienGTGT(ChiTietHoaDon dong) {
        if (dong.getLoaiGTGT() == LoaiGTGT.KHONG_CHIU_THUE || dong.getThueSuatGTGT() == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal truocThue = tinhTienHang(dong).subtract(dong.getTienGiam());
        return ChiTietPhieuKhamDAO.tinhTienThue(truocThue, dong.getThueSuatGTGT()).setScale(2);
    }

    /**
     * Tính tiền phải trả của dòng, lỗi nếu giảm vượt tiền hàng.
     */
    public static BigDecimal tinhThanhTien(ChiTietHoaDon dong) {
        BigDecimal hang = tinhTienHang(dong);
        if (dong.getTienGiam().compareTo(hang) > 0) {
            throw new IllegalArgumentException("Mức giảm vượt tiền hàng trước thuế.");
        }
        return hang.subtract(dong.getTienGiam()).add(tinhTienGTGT(dong));
    }

    /**
     * Ghi khuyến mãi và số tiền đã tính lên dòng hóa đơn; null là bỏ khuyến
     * mãi.
     */
    static void capNhatKhuyenMai(Connection c, com.quanlynhakhoa.entity.Voucher v, HoaDonDAO.DongXemTruoc d)
            throws SQLException {
        JdbcHelper.update(c, """
                UPDATE ChiTietHoaDon SET maVoucher=?,tenKhuyenMai=?,loaiGiam=?,giaTriGiam=?,
                    tienGiam=?,tienGTGT=?,thanhTien=? WHERE maCTHD=?
                """, v == null ? null : v.getMaVoucher(), v == null ? null : v.getTenVoucher(),
                v == null ? null : v.isLoaiGiam(), v == null ? null : v.getGiaGiam(),
                d.tienGiam(), d.tienGTGT(), d.thanhTien(), d.maCTHD());
    }
}
