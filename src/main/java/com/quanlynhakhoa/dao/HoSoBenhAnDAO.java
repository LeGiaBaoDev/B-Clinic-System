package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.HoSoBenhAn;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Truy vấn và tạo hồ sơ bệnh án; nha sĩ chỉ xem hồ sơ bệnh nhân của mình.
 */
public class HoSoBenhAnDAO {

    private static final String SQL_SELECT = """
            SELECT maHSBA, tienSuBenh, maKH
            FROM HoSoBenhAn
            """;

    /**
     * Lấy các hồ sơ bệnh án được phép xem.
     */
    public List<HoSoBenhAn> layTatCa() {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.NHASI);
            return JdbcHelper.query(c, SQL_SELECT
                    + " WHERE (?=1 OR EXISTS(SELECT 1 FROM LichHen lh"
                    + " WHERE lh.maKH=HoSoBenhAn.maKH AND lh.maNV=?)) ORDER BY maHSBA",
                    r -> mapRow(c, r), actor.vaiTro() == VaiTro.QUANLY, actor.maNV());
        });
    }

    /**
     * Lấy hồ sơ bệnh án theo mã.
     */
    public HoSoBenhAn layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.NHASI);
            HoSoBenhAn hs = layTheoMa(c, ma);
            if (hs != null && actor.vaiTro() == VaiTro.NHASI) {
                yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM LichHen WHERE maKH=? AND maNV=?",
                        hs.getKhachHang().getMaKH(), actor.maNV()),
                        "Bạn không được xem bệnh án này.");
            }
            return hs;
        });
    }

    /**
     * Lấy hồ sơ theo mã trên kết nối có sẵn.
     */
    HoSoBenhAn layTheoMa(Connection c, String ma) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maHSBA=?", r -> mapRow(c, r), ma);
    }

    /**
     * Lấy hồ sơ theo mã khách hàng trên kết nối có sẵn.
     */
    HoSoBenhAn layTheoMaKhachHang(Connection c, String maKH) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maKH=?", r -> mapRow(c, r), maKH);
    }

    /**
     * Lấy hồ sơ bệnh án của khách hàng.
     */
    public HoSoBenhAn layTheoKhachHang(String maKH) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.NHASI);
            if (actor.vaiTro() == VaiTro.NHASI) {
                yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM LichHen WHERE maKH=? AND maNV=?",
                        maKH, actor.maNV()), "Bạn không được xem bệnh án này.");
            }
            return layTheoMaKhachHang(c, maKH);
        });
    }

    /**
     * Tạo hồ sơ bệnh án mới.
     */
    public boolean them(HoSoBenhAn hs) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            them(c, hs);
            NhatKy.ghi(c, "TAO_HO_SO", hs.getMaHSBA());
            return true;
        });
    }

    /**
     * Ghi hồ sơ bệnh án mới trên kết nối có sẵn.
     */
    void them(Connection c, HoSoBenhAn hs) throws SQLException {
        String ma = MaSinh.maMoi(c, MaSinh.Bang.HO_SO, null);
        JdbcHelper.update(c, "INSERT INTO HoSoBenhAn(maHSBA,maKH,tienSuBenh) VALUES(?,?,?)",
                ma, hs.getKhachHang().getMaKH(), hs.getTienSuBenh());
        hs.setMaHSBA(ma);
    }

    /**
     * Chuyển một dòng kết quả thành hồ sơ bệnh án.
     */
    private HoSoBenhAn mapRow(Connection c, ResultSet r) throws SQLException {
        return new HoSoBenhAn(
                r.getString("maHSBA"),
                r.getString("tienSuBenh"),
                new KhachHangDAO().layTheoMa(c, r.getString("maKH")));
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
