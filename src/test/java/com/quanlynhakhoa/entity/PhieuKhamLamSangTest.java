package com.quanlynhakhoa.entity;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PhieuKhamLamSangTest {

    private static PhieuKham.LamSang voi(String trieuChung, String chanDoan) {
        return new PhieuKham.LamSang(trieuChung, null, null, null, chanDoan, null, null, null, null, null, null, null);
    }

    @Test
    void quaDoDai_baoLoiKhongCat() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> voi("x".repeat(501), "a"));
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void moTa_ghepCacOCoGiaTri() {
        PhieuKham.LamSang ls = new PhieuKham.LamSang("Đau răng", "2 ngày", "Nặng", " ", "Viêm tủy", "Răng 36", null,
                null, null, null, null, null);
        assertEquals("Đau răng · 2 ngày · đau nặng", ls.moTaTrieuChung());
        assertEquals("Viêm tủy · Răng 36", ls.moTaChanDoan());
    }
}
