package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VoucherTest {
    private static final LocalDate START = LocalDate.of(2026, 11, 1);
    private Voucher voucher() {
        return new Voucher(null, "Ưu đãi tháng 11", true, BigDecimal.valueOf(10), BigDecimal.valueOf(0), START, START.plusDays(10), true);
    }

    @Test void giaGiam_trong_biTuChoi_mucToiDaTrongLaKhongGioiHan() {
        assertThrows(IllegalArgumentException.class, () -> voucher().setGiaGiam(null));
        Voucher v = voucher();
        v.setGiaTriGiamToiDa(null);
        assertEquals(0, v.getGiaTriGiamToiDa().signum());
    }
    @Test void doiLoaiGiam_giaTriVuot100_giuNguyenLoaiCu() {
        Voucher v = new Voucher(null, "Giảm tiền", false, BigDecimal.valueOf(50000), BigDecimal.valueOf(0), START, START.plusDays(10), true);
        assertThrows(IllegalArgumentException.class, () -> v.setLoaiGiam(true));
        assertFalse(v.isLoaiGiam());
    }
    @Test void hieuLuc_baoGomHaiDau_vaTrangThai() {
        Voucher v = voucher();
        assertTrue(v.kiemTraHieuLuc(START));
        assertTrue(v.kiemTraHieuLuc(START.plusDays(10)));
        assertFalse(v.kiemTraHieuLuc(START.minusDays(1)));
        assertFalse(v.kiemTraHieuLuc(START.plusDays(11)));
        v.setTrangThai(false);
        assertFalse(v.kiemTraHieuLuc(START));
    }
    @Test void giaTriGiam_bienHopLe_vaKhongHopLe() {
        Voucher v = voucher();
        v.setGiaGiam(BigDecimal.valueOf(100));
        assertThrows(IllegalArgumentException.class, () -> v.setGiaGiam(BigDecimal.valueOf(100.01)));
        assertThrows(IllegalArgumentException.class, () -> v.setGiaGiam(BigDecimal.valueOf(0)));
        assertThrows(IllegalArgumentException.class, () -> v.setGiaGiam(BigDecimal.valueOf(-1)));
        assertThrows(IllegalArgumentException.class, () -> v.setGiaTriGiamToiDa(BigDecimal.valueOf(-1)));
    }
    @Test void ngay_thuTuBatBuoc_caHaiSetter() {
        Voucher v = voucher();
        assertThrows(IllegalArgumentException.class, () -> v.setNgayKetThuc(START));
        assertThrows(IllegalArgumentException.class, () -> v.setNgayBatDau(START.plusDays(10)));
        assertThrows(IllegalArgumentException.class, () -> v.setNgayBatDau(null));
        assertThrows(IllegalArgumentException.class, () -> v.setNgayKetThuc(null));
    }
    @Test void maVaTen_kiemTraDinhDang() {
        Voucher v = voucher();
        v.setMaVoucher("VC001");
        v.setTenVoucher("  Ưu đãi mới  ");
        assertEquals("Ưu đãi mới", v.getTenVoucher());
        assertThrows(IllegalArgumentException.class, () -> v.setMaVoucher("VC1000"));
        for (String name : new String[]{null, " ", "A", "A".repeat(101)}) {
            assertThrows(IllegalArgumentException.class, () -> v.setTenVoucher(name));
        }
    }
}
