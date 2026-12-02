package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.quanlynhakhoa.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaiKhoanDangNhapKhoaTamTest {

    private static final String TEN = "khong.ton.tai.khoa.tam";

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @BeforeEach
    @AfterEach
    void sach() {
        TaiKhoanDAO.xoaKhoaTam();
    }

    @Test
    void saiNamLan_biKhoaTamKeCaMatKhauDung() {
        TaiKhoanDAO dao = new TaiKhoanDAO();
        for (int i = 0; i < TaiKhoanDAO.SO_LAN_SAI_TOI_DA; i++) {
            assertThrows(BusinessException.class, () -> dao.dangNhap(TEN, "sai-mat-khau"));
        }
        BusinessException ex = assertThrows(BusinessException.class, () -> dao.dangNhap(TEN, "sai-mat-khau"));
        assertTrue(ex.getMessage().contains("thử lại sau"), ex.getMessage());
    }
}
