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

    @Test void tinhTomTat_tachThueTheoMuc_vaTruVoucherTruocThue() {
        var ds = java.util.List.of(dong("0", "100000", "0"), dong("5", "200000", "10000"),
                dong("10", "300000", "30000"));
        LocalDate start = LocalDate.of(2026, 11, 1);
        Voucher v = new Voucher(null, "Ưu đãi", false, new BigDecimal("40000"), null, start, start.plusDays(10), true);
        var t = tom(ds, v);
        bang("600000", t.tienHang());
        bang("40000", t.tienGiam());
        // Giảm 40.000 trước thuế, phân bổ theo tiền hàng: 6.666,67 / 13.333,33 / 20.000.
        bang("37333", t.tienThue());
        bang("93333.33", t.doanhSoKCT());
        bang("9333", t.thue5());
        bang("28000", t.thue10());
        bang("597333", t.tongThanhToan());
        bang("640000", tom(ds, null).tongThanhToan());
        bang("1667", HoaDonDAO.tinhTienThoi(new BigDecimal("599000"), t.tongThanhToan()));
    }

    @Test void tinhTomTat_lamTronTungDongTheoMucThue() {
        var ds = java.util.List.of(dong("10", "199999", "19999"), dong("10", "1", "0"));
        Voucher v = new Voucher(null, "Giảm 1%", true, BigDecimal.ONE, null,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 10), true);
        var t = tom(ds, v);
        // Giảm 2.000 trên 200.000 tiền hàng, chia 1.999,99 / 0,01.
        bang("2000", t.tienGiam());
        bang("19800", t.thue10());
        bang("217800", t.tongThanhToan());
    }

    private static HoaDonDAO.XemTruocThanhToan tom(
            java.util.List<ChiTietPhieuKhamDAO.DongThanhToan> ds, Voucher v) {
        var rows = new java.util.ArrayList<HoaDonDAO.DongHoaDon>();
        var chon = new java.util.HashMap<String, Voucher>();
        for (var d : ds) {
            rows.add(new HoaDonDAO.DongHoaDon(d.maCTPK(), d.maDV(), d.tenDV(), d.donViTinh(), d.soLuong(),
                    d.donGia(), d.mucThueGTGT(), d.thanhTien(), BigDecimal.ZERO, d.tienThue(),
                    d.thanhTien().add(d.tienThue()), null, null, 2));
            if (v != null) chon.put(d.maDV(), v);
        }
        return com.quanlynhakhoa.dao.support.KhuyenMaiHoaDon.tinh(rows, chon);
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
