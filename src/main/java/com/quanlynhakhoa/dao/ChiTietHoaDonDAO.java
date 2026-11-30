package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.ChiTietHoaDon;
import com.quanlynhakhoa.entity.enums.LoaiGTGT;
import java.math.BigDecimal;
import java.sql.*;

/** Dòng hóa đơn là bản chụp dịch vụ tại lúc lập; chỉ được tạo cùng hóa đơn. */
public class ChiTietHoaDonDAO {

    /** Chụp mọi dòng điều trị của phiếu khám vào hóa đơn, trong transaction của HoaDonDAO. */
    void them(Connection c, String maHD, String maPK) throws SQLException {
        JdbcHelper.update(c, """
                INSERT ChiTietHoaDon(maHD,maPK,maCTPK,maDV,tenDichVu,donViTinh,soLuong,donGia,
                    loaiGTGT,thueSuatGTGT,tienHang,tienGTGT,tienGiam,thanhTien)
                SELECT ?,ct.maPK,ct.maCTPK,ct.maDV,d.tenDV,ct.donViTinh,ct.soLuong,ct.donGia,
                    ct.loaiGTGT,CASE WHEN ct.loaiGTGT=N'KHONG_CHIU_THUE' THEN NULL ELSE ct.mucThueGTGT END,
                    ct.thanhTien,ROUND(ct.thanhTien*ct.mucThueGTGT/100,0),0,
                    ct.thanhTien+ROUND(ct.thanhTien*ct.mucThueGTGT/100,0)
                FROM ChiTietPhieuKham ct JOIN DichVu d ON d.maDV=ct.maDV WHERE ct.maPK=?
                """, maHD, maPK);
    }

    public static BigDecimal tinhTienHang(ChiTietHoaDon dong) {
        return ChiTietPhieuKhamDAO.tinhThanhTien(dong.getDonGia(), dong.getSoLuong()).setScale(2);
    }

    public static BigDecimal tinhTienGTGT(ChiTietHoaDon dong) {
        if (dong.getLoaiGTGT() == LoaiGTGT.KHONG_CHIU_THUE || dong.getThueSuatGTGT() == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return ChiTietPhieuKhamDAO.tinhTienThue(tinhTienHang(dong), dong.getThueSuatGTGT()).setScale(2);
    }

    /** Tiền phải trả của dòng; báo lỗi nếu mức giảm vượt tổng sau thuế. */
    public static BigDecimal tinhThanhTien(ChiTietHoaDon dong) {
        BigDecimal con = tinhTienHang(dong).add(tinhTienGTGT(dong)).subtract(dong.getTienGiam());
        if (con.signum() < 0) {
            throw new IllegalArgumentException("Mức giảm vượt tổng sau thuế.");
        }
        return con;
    }
}
