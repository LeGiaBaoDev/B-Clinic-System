package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.DotDieuTriBuoi;
import com.quanlynhakhoa.entity.enums.TrangThaiBuoiDieuTri;

/**
 * Bảng DotDieuTri_Buoi; chỉ chạy trong kết nối của DAO đợt điều trị (cùng một
 * giao dịch).
 */
class DotDieuTriBuoiDAO {

    /**
     * Lấy các buổi của một đợt điều trị.
     */
    List<DotDieuTriBuoi> timTheoDot(Connection c, String maDot) throws SQLException {
        return JdbcHelper.query(c, "SELECT maDot,maBuoi,maPK,ngayDuKien,trangThai,chiPhi,rangDuKien,noiDung,gioDuKien,maLH"
                + " FROM DotDieuTri_Buoi WHERE maDot=? ORDER BY maBuoi",
                r -> new DotDieuTriBuoi(r.getString(1), r.getInt(2), r.getString(3), r.getObject(4, LocalDate.class),
                        TrangThaiBuoiDieuTri.valueOf(r.getString(5)), r.getBigDecimal(6), r.getString(7), r.getString(8),
                        r.getObject(9, LocalTime.class), r.getString(10)), maDot);
    }

    /**
     * Lấy mã đợt chứa phiếu khám.
     */
    String maDotCuaPhieu(Connection c, String maPK) throws SQLException {
        return JdbcHelper.one(c, "SELECT maDot FROM DotDieuTri_Buoi WHERE maPK=?", r -> r.getString(1), maPK);
    }

    /**
     * Thêm một buổi vào đợt điều trị.
     */
    void them(Connection c, DotDieuTriBuoi b) throws SQLException {
        JdbcHelper.update(c, "INSERT DotDieuTri_Buoi(maDot,maBuoi,maPK,ngayDuKien,gioDuKien,trangThai,chiPhi,rangDuKien,noiDung,maLH)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?)",
                b.getMaDot(), b.getMaBuoi(), b.getMaPK(), b.getNgayDuKien(),
                b.getGioDuKien() == null ? null : java.sql.Time.valueOf(b.getGioDuKien().withNano(0)),
                b.getTrangThai().name(), b.getChiPhi(), b.getRangDuKien(), b.getNoiDung(), b.getMaLH());
    }
}
