package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.Voucher;
import com.quanlynhakhoa.exception.BusinessException;
import java.math.*;
import java.sql.*;
import java.util.*;

/**
 * Chọn mã và phân bổ giảm giá trên dòng hóa đơn.
 *
 * <p>Chế độ tự động chọn đúng một mã cho tổng phải trả thấp nhất (đã gồm thuế); mã đó chỉ giảm
 * một lần trên tổng tiền hàng chưa thuế của các dòng nó phủ rồi phân bổ xuống dòng bằng lũy kế. Hàm
 * {@link #tinh} là nguồn duy nhất dùng cho cả xem trước trên màn hình và lúc ghi DB, nên hai nơi
 * không thể lệch nhau.</p>
 */
final class KhuyenMaiHoaDon {
    private KhuyenMaiHoaDon() { }

    static void apDung(Connection c, String maHD, HoaDonDAO.CachChonVoucher cach, String maNhap)
            throws SQLException {
        BigDecimal daThu = JdbcHelper.one(c,
                "SELECT tongDaThu FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHD=?",
                r -> r.getBigDecimal(1), maHD);
        if (daThu == null) throw new BusinessException("Hóa đơn không tồn tại.");
        if (daThu.signum() > 0) {
            // Đã thu lần đầu thì khuyến mãi đã chốt: tự động/giữ nguyên không đổi, còn cố đổi thì báo lỗi.
            if (cach == HoaDonDAO.CachChonVoucher.TU_DONG
                    || cach == HoaDonDAO.CachChonVoucher.GIU_NGUYEN) {
                return;
            }
            throw new BusinessException("Khuyến mãi đã chốt sau lần thu đầu tiên.");
        }
        if (cach == HoaDonDAO.CachChonVoucher.GIU_NGUYEN) return;

        List<HoaDonDAO.DongHoaDon> rows = HoaDonDAO.layDongHoaDon(c, maHD);
        List<HoaDonDAO.VoucherGoiY> goiY = HoaDonDAO.layVoucherGoiY(c, maHD);
        Map<String, Voucher> chon = chonVoucher(rows, goiY, cach, maNhap);
        HoaDonDAO.XemTruocThanhToan kq = tinh(rows, chon);

        for (HoaDonDAO.DongXemTruoc d : kq.dong()) {
            Voucher v = chon.get(d.maDV());
            JdbcHelper.update(c, """
                    UPDATE ChiTietHoaDon SET maVoucher=?,tenKhuyenMai=?,loaiGiam=?,giaTriGiam=?,
                        tienGiam=?,tienGTGT=?,thanhTien=? WHERE maCTHD=?
                    """, v == null ? null : v.getMaVoucher(), v == null ? null : v.getTenVoucher(),
                    v == null ? null : v.isLoaiGiam(), v == null ? null : v.getGiaGiam(),
                    d.tienGiam(), d.tienGTGT(), d.thanhTien(), d.maCTHD());
        }
        // Chỉ giữ cột cũ khi hóa đơn có đúng một mã; nguồn hiển thị vẫn là ChiTietHoaDon.
        List<String> codes = kq.maVoucherDaAp();
        JdbcHelper.update(c, "UPDATE HoaDon SET maVoucher=? WHERE maHD=?",
                codes.size() == 1 ? codes.get(0) : null, maHD);
    }

    /**
     * Chọn voucher theo cách người dùng đã chọn. Tự động chỉ chọn một mã tốt nhất cho cả hóa đơn;
     * mã cụ thể được áp cho các dịch vụ mà mã đó phủ.
     * Kết quả là map mã dịch vụ → voucher; map rỗng nghĩa là không giảm.
     */
    static Map<String, Voucher> chonVoucher(List<HoaDonDAO.DongHoaDon> rows,
            List<HoaDonDAO.VoucherGoiY> goiY, HoaDonDAO.CachChonVoucher cach, String maNhap) {
        if (cach == HoaDonDAO.CachChonVoucher.KHONG_AP_DUNG) return Map.of();
        if (cach == HoaDonDAO.CachChonVoucher.MA_CU_THE) {
            if (maNhap == null || maNhap.isBlank()) {
                throw new BusinessException("Vui lòng chọn voucher.");
            }
            HoaDonDAO.VoucherGoiY g = goiY.stream()
                    .filter(x -> x.voucher().getMaVoucher().equals(maNhap))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            "Voucher không phù hợp với dịch vụ hoặc đã hết hiệu lực."));
            Map<String, Voucher> chon = new HashMap<>();
            for (String maDV : g.maDichVu()) chon.put(maDV, g.voucher());
            return chon;
        }
        // TU_DONG: chọn một mã duy nhất cho tổng phải trả thấp nhất (đã gồm thuế).
        // Nếu hai mã cùng tổng phải trả, ưu tiên mã giảm nhiều hơn; goiY đã sắp theo mã nên
        // trường hợp còn lại (cùng tổng, cùng giảm) chọn mã nhỏ hơn một cách ổn định.
        Map<String, Voucher> chonTotNhat = Map.of();
        BigDecimal tongTotNhat = null;
        BigDecimal giamTotNhat = BigDecimal.ZERO;
        for (HoaDonDAO.VoucherGoiY g : goiY) {
            Map<String, Voucher> chon = new HashMap<>();
            for (String maDV : g.maDichVu()) chon.put(maDV, g.voucher());
            HoaDonDAO.XemTruocThanhToan kq = tinh(rows, chon);
            if (kq.tienGiam().signum() == 0) continue;
            int soSanh = tongTotNhat == null ? -1 : kq.tongThanhToan().compareTo(tongTotNhat);
            if (soSanh < 0 || (soSanh == 0 && kq.tienGiam().compareTo(giamTotNhat) > 0)) {
                chonTotNhat = chon;
                tongTotNhat = kq.tongThanhToan();
                giamTotNhat = kq.tienGiam();
            }
        }
        return chonTotNhat;
    }

    /** Tính toàn bộ dòng và tổng hợp; không đọc/ghi DB. */
    static HoaDonDAO.XemTruocThanhToan tinh(List<HoaDonDAO.DongHoaDon> rows,
            Map<String, Voucher> chon) {
        Map<String, Voucher> voucherTheoMa = new LinkedHashMap<>();
        Map<String, BigDecimal> tongTheoMa = new LinkedHashMap<>();
        for (HoaDonDAO.DongHoaDon row : rows) {
            Voucher v = chon.get(row.maDV());
            if (v == null) continue;
            voucherTheoMa.put(v.getMaVoucher(), v);
            tongTheoMa.merge(v.getMaVoucher(), row.tienHang(), BigDecimal::add);
        }
        // Mỗi mã tính giảm đúng một lần trên tổng tiền hàng chưa thuế của các dòng gắn mã.
        Map<String, BigDecimal> giamTheoMa = new HashMap<>();
        for (Map.Entry<String, BigDecimal> e : tongTheoMa.entrySet()) {
            giamTheoMa.put(e.getKey(),
                    VoucherDAO.tinhTienGiam(voucherTheoMa.get(e.getKey()), e.getValue()));
        }

        List<HoaDonDAO.DongXemTruoc> dong = new ArrayList<>();
        BigDecimal hang = BigDecimal.ZERO;
        BigDecimal thue = BigDecimal.ZERO;
        BigDecimal giam = BigDecimal.ZERO;
        BigDecimal[] theoMuc = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        BigDecimal[] thueTheoMuc = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        Map<String, BigDecimal> luyKe = new HashMap<>();
        Set<String> daAp = new LinkedHashSet<>();
        for (HoaDonDAO.DongHoaDon row : rows) {
            Voucher v = chon.get(row.maDV());
            BigDecimal giamDong = BigDecimal.ZERO;
            if (v != null) {
                String ma = v.getMaVoucher();
                BigDecimal full = giamTheoMa.get(ma);
                BigDecimal tong = tongTheoMa.get(ma);
                BigDecimal before = luyKe.getOrDefault(ma, BigDecimal.ZERO);
                BigDecimal after = before.add(row.tienHang());
                giamDong = full.multiply(after).divide(tong, 2, RoundingMode.HALF_UP)
                        .subtract(full.multiply(before).divide(tong, 2, RoundingMode.HALF_UP))
                        .min(row.tienHang());
                luyKe.put(ma, after);
                if (ma != null) daAp.add(ma);
            }
            BigDecimal muc = row.thueSuatGTGT() == null ? BigDecimal.ZERO : row.thueSuatGTGT();
            BigDecimal thueDong = muc.signum() == 0 ? BigDecimal.ZERO
                    : row.phienBanCongThuc() == 1
                            ? ChiTietPhieuKhamDAO.tinhTienThue(row.tienHang(), muc)
                            : ChiTietPhieuKhamDAO.tinhTienThue(row.tienHang().subtract(giamDong), muc);
            BigDecimal thanhTien = row.tienHang().subtract(giamDong).add(thueDong);
            hang = hang.add(row.tienHang());
            giam = giam.add(giamDong);
            thue = thue.add(thueDong);
            int nhom = nhomThue(muc);
            theoMuc[nhom] = theoMuc[nhom].add(row.tienHang().subtract(giamDong));
            thueTheoMuc[nhom] = thueTheoMuc[nhom].add(thueDong);
            dong.add(new HoaDonDAO.DongXemTruoc(row.maCTHD(), row.maDV(), row.tenDichVu(),
                    row.donViTinh(), row.soLuong(), row.donGia(), row.thueSuatGTGT(),
                    row.tienHang(), giamDong, thueDong, thanhTien,
                    v == null ? null : v.getMaVoucher()));
        }
        return new HoaDonDAO.XemTruocThanhToan(List.copyOf(dong), hang, thue, giam,
                hang.subtract(giam).add(thue), theoMuc[0], thueTheoMuc[1], thueTheoMuc[2],
                List.copyOf(daAp));
    }

    static int nhomThue(BigDecimal muc) {
        return switch (muc.intValueExact()) {
            case 0 -> 0;
            case 5 -> 1;
            case 10 -> 2;
            default -> throw new IllegalStateException("Mức thuế chưa hỗ trợ: " + muc);
        };
    }
}
