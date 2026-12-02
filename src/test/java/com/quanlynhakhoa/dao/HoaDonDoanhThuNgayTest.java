package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class HoaDonDoanhThuNgayTest {

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @Test
    void doanhThuTheoNgay_du7NgayKetThucHomNay() {
        DaoTestSupport.dangNhap(com.quanlynhakhoa.entity.enums.VaiTro.LETAN);
        var kq = new HoaDonDAO().doanhThuTheoNgay(LocalDate.now(), 7);
        assertEquals(7, kq.size());
        assertEquals(LocalDate.now(), kq.keySet().stream().reduce((a, b) -> b).orElseThrow());
    }
}
