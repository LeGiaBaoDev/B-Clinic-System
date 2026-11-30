package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.entity.Voucher;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VoucherTinhTienTest {
    private static void bang(String mong, BigDecimal thuc) {
        assertEquals(0, new BigDecimal(mong).compareTo(thuc), thuc.toPlainString());
    }

    @Test void tinhTomTat_tachThueTheoMuc_vaTruVoucher() {
        var ds = java.util.List.of(dong("0", "100000", "0"), dong("5", "200000", "10000"),
                dong("10", "300000", "30000"));
        LocalDate start = LocalDate.of(2026, 11, 1);
        Voucher v = new Voucher(null, "Ưu đãi", false, new BigDecimal("40000"), null, start, start.plusDays(10), true);
        var t = HoaDonDAO.tinhTomTat(ds, v);
        bang("600000", t.tienHang());
        bang("40000", t.tienThue());
        bang("100000", t.doanhSoKCT());
        bang("10000", t.thue5());
        bang("30000", t.thue10());
        bang("40000", t.tienGiam());
        bang("600000", t.tongThanhToan());
        bang("640000", HoaDonDAO.tinhTomTat(ds, null).tongThanhToan());
        bang("-1000", HoaDonDAO.tinhTienThoi(new BigDecimal("599000"), t.tongThanhToan()));
    }

    private static ChiTietPhieuKhamDAO.DongThanhToan dong(String muc, String thanhTien, String thue) {
        return new ChiTietPhieuKhamDAO.DongThanhToan(1, "DV001", "Dịch vụ", "Lần", 1, new BigDecimal(thanhTien),
                new BigDecimal(muc), new BigDecimal(thanhTien), new BigDecimal(thue));
    }

    @Test void tinhTienGiam_phanTram_gioiHan_vaKhongVuotTong() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        Voucher v = new Voucher(null, "Ưu đãi", true, BigDecimal.TEN, BigDecimal.ZERO, start, start.plusDays(10), true);
        BigDecimal tong = new BigDecimal("100000");
        bang("10000", VoucherDAO.tinhTienGiam(v, tong));
        v.setGiaTriGiamToiDa(new BigDecimal("5000"));
        bang("5000", VoucherDAO.tinhTienGiam(v, tong));
        v.setLoaiGiam(false);
        v.setGiaGiam(new BigDecimal("200000"));
        bang("100000", VoucherDAO.tinhTienGiam(v, tong));
        bang("0", VoucherDAO.tinhTienGiam(v, BigDecimal.ZERO));
        bang("0", VoucherDAO.tinhTienGiam(v, BigDecimal.ONE.negate()));
    }
}
