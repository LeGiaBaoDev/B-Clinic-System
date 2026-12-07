package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.PhieuThu;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Ghi nhận thu tiền cho hóa đơn, chống ghi trùng bằng khóa yêu cầu.
 */
public class PhieuThuDAO {

    /**
     * Thu tiền một đợt, tự chọn voucher.
     */
    public PhieuThu thuTien(String maHD, BigDecimal soTien, String hinhThuc, String khoaYeuCau, String maThamChieu) {
        return thuTien(maHD, soTien, hinhThuc, khoaYeuCau, maThamChieu, HoaDonDAO.CachChonVoucher.TU_DONG, null);
    }

    /**
     * Thu một đợt theo cách chọn voucher người thu đã thấy.
     */
    public PhieuThu thuTien(String maHD, BigDecimal soTien, String hinhThuc, String khoaYeuCau, String maThamChieu,
            HoaDonDAO.CachChonVoucher cach, String voucher) {
        if (soTien == null || soTien.signum() <= 0 || soTien.scale() > 2) {
            throw new BusinessException("Số tiền thu không hợp lệ.");
        }
        return JdbcHelper.transaction(c -> {
            if (khoaYeuCau == null || !JdbcHelper.exists(c, "SELECT 1 FROM PhieuThu WHERE khoaYeuCau=?", khoaYeuCau)) {
                HoaDonDAO.apDungKhuyenMai(c, maHD, cach, voucher);
            
            }return ghi(c, maHD, soTien, hinhThuc, khoaYeuCau, maThamChieu);
        });
    }

    /**
     * Thu hết công nợ hóa đơn và trả tiền thối.
     */
    BigDecimal thanhToanHet(String maHD, String hinhThuc, BigDecimal khachDua,
            HoaDonDAO.CachChonVoucher cach, String voucher) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            MaSinh.khoa(c, "BClinic:thu:" + maHD);
            HoaDonDAO.apDungKhuyenMai(c, maHD, cach, voucher);
            BigDecimal conNo = JdbcHelper.one(c, "SELECT conNo FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHD=?", r -> r.getBigDecimal(1), maHD);
            if (conNo != null && conNo.signum() == 0 && JdbcHelper.exists(c,
                    "SELECT 1 FROM HoaDon WHERE maHD=? AND trangThai=0 AND tongThanhToan=0", maHD)) {
                // Voucher phủ 100%: không có tiền để thu nên không tạo phiếu thu 0 đồng (CK_PT_Tien), chốt thẳng đã thanh toán.
                var nguoiThu = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
                JdbcHelper.update(c, "UPDATE HoaDon SET trangThai=1,trangThaiThanhToan=N'DA_THANH_TOAN',ngayThanhToan=?,"
                        + "hinhThucThanhToan=?,maNV_ThuNgan=? WHERE maHD=? AND trangThai=0 AND tongThanhToan=0",
                        LocalDateTime.now().withNano(0), hinhThuc, nguoiThu.maNV(), maHD); // cùng nguồn giờ với phiếu thu (CK_HD_ngayTT)
                return khachDua == null ? BigDecimal.ZERO : khachDua;
            }
            if (conNo == null || conNo.signum() <= 0) {
                throw new BusinessException("Hóa đơn không tồn tại hoặc đã thanh toán.");
            }
            if (khachDua == null || khachDua.compareTo(conNo) < 0 || HoaDon.CHUYEN_KHOAN.equals(hinhThuc) && khachDua.compareTo(conNo) != 0) {
                throw new BusinessException("Số tiền khách đưa không phù hợp.");
            }
            ghi(c, maHD, conNo, hinhThuc, UUID.randomUUID().toString(), null);
            return HoaDonDAO.tinhTienThoi(khachDua, conNo);
        });
    }

    /**
     * Ghi một lần thu vào hóa đơn; không được vượt công nợ.
     */
    public static void ghiNhan(HoaDon hoaDon, PhieuThu phieu) {
        Objects.requireNonNull(phieu, "Thiếu phiếu thu.");
        BigDecimal soTien = phieu.getSoTienThu();
        if (soTien.signum() <= 0 || soTien.compareTo(HoaDonDAO.tinhConNo(hoaDon)) > 0) {
            throw new IllegalArgumentException("Số tiền vượt công nợ hoặc không hợp lệ.");
        }
        hoaDon.themPhieuThu(phieu, hoaDon.getTongDaThu().add(soTien));
    }

    /**
     * Ghi phiếu thu vào DB, kiểm tra khóa trùng và công nợ.
     */
    private PhieuThu ghi(Connection c, String maHD, BigDecimal soTien, String hinhThuc, String key, String ref) throws SQLException {
        var actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
        if (maHD == null || !maHD.matches("HD\\d{9}") || key == null || key.isBlank() || key.length() > 100) {
            throw new BusinessException("Thiếu mã hóa đơn hoặc khóa chống trùng.");
        }
        if (!HoaDon.TIEN_MAT.equals(hinhThuc) && !HoaDon.CHUYEN_KHOAN.equals(hinhThuc)) {
            throw new BusinessException("Hình thức thanh toán không hợp lệ.");
        }
        MaSinh.khoa(c, "BClinic:thu:" + maHD);
        PhieuThu existing = JdbcHelper.one(c, "SELECT * FROM PhieuThu WITH(UPDLOCK,HOLDLOCK) WHERE khoaYeuCau=?", r -> map(c, r), key);
        if (existing != null) {
            if (!maHD.equals(existing.getHoaDon().getMaHD()) || existing.getSoTienThu().compareTo(soTien) != 0
                    || !hinhThuc.equals(existing.getHinhThucThanhToan()) || !actor.maNV().equals(existing.getThuNgan().getMaNV())) {
                throw new BusinessException("Khóa chống trùng đã dùng cho giao dịch khác.");
            }
            return existing;
        }
        BigDecimal conNo = JdbcHelper.one(c, "SELECT conNo FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHD=?", r -> r.getBigDecimal(1), maHD);
        if (conNo == null || soTien.compareTo(conNo) > 0 || soTien.signum() <= 0) {
            throw new BusinessException("Số tiền vượt công nợ.");
        }
        String ma = MaSinh.maMoi(c, MaSinh.Bang.PHIEU_THU, LocalDate.now());
        LocalDateTime now = LocalDateTime.now().withNano(0);
        JdbcHelper.update(c, "INSERT PhieuThu(maPT,maHD,ngayThu,soTienThu,hinhThucThanhToan,maNVThu,maThamChieu,khoaYeuCau) VALUES(?,?,?,?,?,?,?,?)",
                ma, maHD, now, soTien, hinhThuc, actor.maNV(), ref, key);
        NhatKy.ghi(c, "THU_TIEN", ma + " / " + maHD);
        return JdbcHelper.one(c, "SELECT * FROM PhieuThu WHERE maPT=?", r -> map(c, r), ma);
    }

    /**
     * Lấy các phiếu thu của hóa đơn.
     */
    public List<PhieuThu> layTheoHoaDon(String maHD) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return JdbcHelper.query(c, "SELECT * FROM PhieuThu WHERE maHD=? ORDER BY ngayThu,maPT", r -> map(c, r), maHD);
        });
    }

    /**
     * Chuyển một dòng kết quả thành phiếu thu.
     */
    private PhieuThu map(Connection c, ResultSet r) throws SQLException {
        HoaDon hd = new HoaDon();
        hd.setMaHD(r.getString("maHD"));
        NhanVien nv = new NhanVienDAO().layTheoMa(c, r.getString("maNVThu"));
        return new PhieuThu(r.getString("maPT"), hd, r.getObject("ngayThu", LocalDateTime.class), r.getBigDecimal("soTienThu"),
                r.getString("hinhThucThanhToan"), nv, r.getString("maThamChieu"), r.getString("khoaYeuCau"), r.getString("ghiChu"));
    }
}
