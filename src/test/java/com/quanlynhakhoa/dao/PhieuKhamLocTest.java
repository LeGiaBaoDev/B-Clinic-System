package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.enums.VaiTro;
import org.junit.jupiter.api.Test;

class PhieuKhamLocTest {

    private static PhieuKham phieu() {
        PhieuKham pk = new PhieuKham();
        pk.setLoiDan("Kiêng đồ cứng");
        pk.setLamSang(new PhieuKham.LamSang("Đau răng", null, null, null, "Viêm tủy", "Răng 36", null,
                null, null, null, null, null));
        return pk;
    }

    @Test
    void leTanKhongThayDuLieuLamSang() {
        PhieuKham pk = PhieuKhamDAO.loc(phieu(), VaiTro.LETAN);
        assertNull(pk.getLamSang());
        assertNull(pk.getLoiDan());
    }

    @Test
    void nhaSiVanThayDuLieuLamSang() {
        PhieuKham pk = PhieuKhamDAO.loc(phieu(), VaiTro.NHASI);
        assertNotNull(pk.getLamSang());
        assertNotNull(pk.getLoiDan());
    }
}
