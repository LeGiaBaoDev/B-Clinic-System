package com.quanlynhakhoa.dao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.DotDieuTri;
import com.quanlynhakhoa.entity.DotDieuTriBuoi;
import com.quanlynhakhoa.entity.enums.TrangThaiBuoiDieuTri;
import com.quanlynhakhoa.entity.enums.TrangThaiDotDieuTri;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Đợt điều trị nhiều buổi: tạo tự động khi nha sĩ hoàn tất phiếu có dịch vụ làm
 * nhiều buổi.
 */
public class DotDieuTriDAO {

    private final DotDieuTriBuoiDAO buoiDAO = new DotDieuTriBuoiDAO();

    /**
     * Lấy các đợt điều trị của bệnh nhân, mới nhất trước; nha sĩ chỉ thấy đợt
     * của mình.
     */
    public List<DotDieuTri> timTheoKhachHang(String maKH) {
        return JdbcHelper.doc(c -> {
            var actor = PhanQuyen.quyen(c);
            boolean tatCa = actor.vaiTro() != VaiTro.NHASI;
            var dots = JdbcHelper.query(c, "SELECT maDot,maKH,maNV,tenDot,ngayBatDau,ngayKetThucDuKien,tongChiPhi,trangThai,ngayTao"
                    + " FROM DotDieuTri WHERE maKH=? AND (?=1 OR maNV=?) ORDER BY ngayBatDau DESC, maDot DESC",
                    r -> new DotDieuTri(r.getString(1), r.getString(2), r.getString(3), r.getString(4),
                            r.getObject(5, LocalDate.class), r.getObject(6, LocalDate.class), r.getBigDecimal(7),
                            TrangThaiDotDieuTri.valueOf(r.getString(8)), r.getObject(9, LocalDateTime.class), null),
                    maKH, tatCa, actor.maNV());
            for (DotDieuTri d : dots) {
                d.setBuoi(buoiDAO.timTheoDot(c, d.getMaDot()));
            }
            return dots;
        });
    }

    /**
     * Tạo đợt điều trị từ phiếu vừa khám và hẹn tái khám; gọi lại không tạo
     * thêm.
     */
    public String taoTuPhieuKham(String maPK, String tenDot, LocalDate ngayTaiKham, String noiDung, String rangDuKien) {
        if (maPK == null || ngayTaiKham == null) {
            throw new BusinessException("Thiếu phiếu khám hoặc ngày tái khám.");
        }
        return JdbcHelper.transaction(c -> taoTuPhieuKham(c, maPK, tenDot, ngayTaiKham, noiDung, rangDuKien));
    }

    /**
     * Một buổi sau buổi đang khám: ngày giờ hẹn, răng, nội dung, lịch hẹn nếu
     * có.
     */
    public record BuoiMoi(LocalDate ngay, java.time.LocalTime gio, String rang, String noiDung, String maLH) {

    }

    /**
     * Tạo đợt với một buổi sau trong giao dịch của người gọi.
     */
    String taoTuPhieuKham(java.sql.Connection c, String maPK, String tenDot, LocalDate ngayTaiKham, String noiDung,
            String rangDuKien) throws java.sql.SQLException {
        return taoTuPhieuKham(c, maPK, tenDot, java.util.List.of(new BuoiMoi(ngayTaiKham, null, rangDuKien, noiDung, null)));
    }

    /**
     * Tạo đợt gồm buổi 1 là phiếu vừa khám và các buổi sau theo thứ tự ngày.
     */
    String taoTuPhieuKham(java.sql.Connection c, String maPK, String tenDot, java.util.List<BuoiMoi> cacBuoiSau)
            throws java.sql.SQLException {
        if (cacBuoiSau == null || cacBuoiSau.isEmpty() || cacBuoiSau.stream().anyMatch(b -> b.ngay() == null)) {
            throw new BusinessException("Thiếu phiếu khám hoặc ngày tái khám.");
        }
        var actor = PhanQuyen.quyen(c, VaiTro.NHASI);
        String cu = buoiDAO.maDotCuaPhieu(c, maPK);
        if (cu != null) {
            return cu;
        }
        String maKH = JdbcHelper.one(c, "SELECT hs.maKH FROM PhieuKham pk JOIN HoSoBenhAn hs ON hs.maHSBA=pk.maHSBA"
                + " WHERE pk.maPK=? AND pk.trangThai='HOAN_TAT' AND pk.maNV_NhaSiPhuTrach=?",
                r -> r.getString(1), maPK, actor.maNV());
        if (maKH == null) {
            throw new BusinessException("Phiếu khám không tồn tại, chưa hoàn tất hoặc không phải của bạn.");
        }
        java.math.BigDecimal chiPhi = JdbcHelper.one(c,
                "SELECT COALESCE(SUM(soLuong*donGia),0) FROM ChiTietPhieuKham WHERE maPK=?", r -> r.getBigDecimal(1), maPK);
        String ma = MaSinh.maMoi(c, MaSinh.Bang.DOT_DIEU_TRI, null);
        LocalDate homNay = LocalDate.now();
        LocalDate cuoi = cacBuoiSau.get(cacBuoiSau.size() - 1).ngay();
        String ten = tenDot == null || tenDot.isBlank() ? "Điều trị nhiều buổi"
                : tenDot.length() > 150 ? tenDot.substring(0, 150) : tenDot;
        JdbcHelper.update(c, "INSERT DotDieuTri(maDot,maKH,maNV,tenDot,ngayBatDau,ngayKetThucDuKien,tongChiPhi) VALUES(?,?,?,?,?,?,?)",
                ma, maKH, actor.maNV(), ten, homNay, cuoi.isBefore(homNay) ? homNay : cuoi, chiPhi);
        buoiDAO.them(c, new DotDieuTriBuoi(ma, 1, maPK, homNay, TrangThaiBuoiDieuTri.DA_KHAM, chiPhi, null, null, null, null));
        int so = 2;
        for (BuoiMoi b : cacBuoiSau) {
            buoiDAO.them(c, new DotDieuTriBuoi(ma, so++, null, b.ngay(), TrangThaiBuoiDieuTri.CHUA_KHAM, java.math.BigDecimal.ZERO,
                    b.rang() == null || b.rang().length() <= 100 ? b.rang() : b.rang().substring(0, 100),
                    b.noiDung() == null || b.noiDung().length() <= 500 ? b.noiDung() : b.noiDung().substring(0, 500),
                    b.gio(), b.maLH()));
        }
        NhatKy.ghi(c, "TAO_DOT_DIEU_TRI", ma + " / " + maPK);
        return ma;
    }
}
