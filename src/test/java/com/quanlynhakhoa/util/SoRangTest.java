package com.quanlynhakhoa.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.quanlynhakhoa.exception.BusinessException;
import org.junit.jupiter.api.Test;

class SoRangTest {

    @Test
    void chuanHoa_sapXepBoTrungBoChuR() {
        assertEquals("16,17,26,36", SoRang.chuanHoa("R36, 26 ,17 16,16"));
        assertEquals(4, SoRang.dem("R36, 26 ,17 16,16"));
        assertEquals("R16, 17", SoRang.hienThi("17,16"));
    }

    @Test
    void rong_traNull() {
        assertNull(SoRang.chuanHoa("  "));
        assertNull(SoRang.chuanHoa(null));
        assertEquals(0, SoRang.dem(null));
    }

    @Test
    void hopLe_rangVinhVienVaRangSua() {
        assertTrue(SoRang.hopLe(18) && SoRang.hopLe(48) && SoRang.hopLe(55) && SoRang.hopLe(85));
        assertFalse(SoRang.hopLe(19) || SoRang.hopLe(10) || SoRang.hopLe(56) || SoRang.hopLe(91) || SoRang.hopLe(5));
    }

    @Test
    void saiSoRang_nemLoi() {
        assertThrows(BusinessException.class, () -> SoRang.chuanHoa("19"));
        assertThrows(BusinessException.class, () -> SoRang.chuanHoa("16, abc"));
    }
}
