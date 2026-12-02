package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.enums.VaiTro;

public class NhanVienDAO {

    private static final String SQL_SELECT = """
            SELECT maNV, hoTenNV, gioiTinh, sdt, email, chuyenMon
            FROM NhanVien
            """;

    /**
     * Lấy tất cả nhân viên.
     */
    public List<NhanVien> layTatCa() {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return JdbcHelper.query(c, SQL_SELECT + " ORDER BY maNV", this::mapRow);
        });
    }

    /**
     * Lấy nhân viên theo mã.
     */
    public NhanVien layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return layTheoMa(c, ma);
        });
    }

    /**
     * Lấy nhân viên theo mã trên kết nối có sẵn.
     */
    NhanVien layTheoMa(Connection c, String ma) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maNV=?", this::mapRow, ma);
    }

    /**
     * Tìm nhân viên theo từ khóa.
     */
    public List<NhanVien> timKiem(String tuKhoa) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return JdbcHelper.query(c, SQL_SELECT
                    + " WHERE maNV LIKE ? OR hoTenNV LIKE ? OR sdt LIKE ? ORDER BY maNV",
                    this::mapRow, JdbcHelper.tuKhoa(tuKhoa), JdbcHelper.tuKhoa(tuKhoa),
                    JdbcHelper.tuKhoa(tuKhoa));
        });
    }

    /**
     * Lấy nha sĩ có tài khoản hoạt động, dùng cho lịch trực và đặt lịch.
     */
    public List<NhanVien> layNhaSiDangHoatDong() {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c);
            return JdbcHelper.query(c, SQL_SELECT + " WHERE EXISTS(SELECT 1 FROM TaiKhoan tk"
                    + " WHERE tk.maNV=NhanVien.maNV AND tk.vaiTro='NHASI' AND tk.trangThai=1)"
                    + " ORDER BY maNV", this::mapRow);
        });
    }

    /**
     * Thêm nhân viên mới, chỉ Quản lý.
     */
    public boolean them(NhanVien nv) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            them(c, nv);
            NhatKy.ghi(c, "THEM_NHAN_VIEN", nv.getMaNV());
            return true;
        });
    }

    /**
     * Thêm nhân viên, suy vai trò từ chuyên môn.
     */
    void them(Connection c, NhanVien nv) throws SQLException {
        String cm = nv.getChuyenMon() == null ? "" : nv.getChuyenMon().toLowerCase(java.util.Locale.ROOT);
        VaiTro role = cm.contains("nha sĩ") ? VaiTro.NHASI : cm.contains("lễ tân") ? VaiTro.LETAN : VaiTro.QUANLY;
        them(c, nv, role);
    }

    /**
     * Thêm nhân viên với vai trò chỉ định và sinh mã theo vai trò.
     */
    void them(Connection c, NhanVien nv, VaiTro vaiTro) throws SQLException {
        new NhanVien(null, nv.getHoTenNV(), nv.isGioiTinh(),
                nv.getSdt(), nv.getEmail(), nv.getChuyenMon());

        String ma = MaSinh.maNhanVien(c, vaiTro);
        JdbcHelper.update(c, "INSERT INTO NhanVien(maNV,hoTenNV,gioiTinh,sdt,email,chuyenMon)"
                + " VALUES(?,?,?,?,?,?)",
                ma, nv.getHoTenNV(), nv.isGioiTinh(), nv.getSdt(),
                nv.getEmail(), nv.getChuyenMon());
        nv.setMaNV(ma);
    }

    /**
     * Cập nhật thông tin nhân viên.
     */
    public boolean capNhat(NhanVien nv) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            new NhanVien(nv);
            boolean ok = capNhat(c, nv);
            if (ok) {
                NhatKy.ghi(c, "CAP_NHAT_NHAN_VIEN", nv.getMaNV());
            }
            return ok;
        });
    }

    /**
     * Cập nhật nhân viên trên kết nối có sẵn.
     */
    boolean capNhat(Connection c, NhanVien nv) throws SQLException {
        return JdbcHelper.update(c,
                "UPDATE NhanVien SET hoTenNV=?,gioiTinh=?,sdt=?,email=?,chuyenMon=? WHERE maNV=?",
                nv.getHoTenNV(), nv.isGioiTinh(), nv.getSdt(), nv.getEmail(),
                nv.getChuyenMon(), nv.getMaNV()) == 1;
    }

    /**
     * Chuyển một dòng kết quả thành nhân viên.
     */
    private NhanVien mapRow(ResultSet r) throws SQLException {
        return NhanVien.tuDuLieu(
                r.getString("maNV"),
                r.getString("hoTenNV"),
                r.getBoolean("gioiTinh"),
                r.getString("sdt"),
                r.getString("email"),
                r.getString("chuyenMon"));
    }
}
