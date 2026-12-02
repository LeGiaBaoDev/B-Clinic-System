package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.quanlynhakhoa.exception.BusinessException;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DotDieuTriDAOTest {

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @Test
    void thieuNgayTaiKham_nemLoi() {
        DaoTestSupport.dangNhap(com.quanlynhakhoa.entity.enums.VaiTro.NHASI);
        assertThrows(BusinessException.class,
                () -> new DotDieuTriDAO().taoTuPhieuKham("PK261202201", "Điều trị tủy", null, null, null));
    }

    @Test
    void phieuKhongTonTai_nemLoi() {
        DaoTestSupport.dangNhap(com.quanlynhakhoa.entity.enums.VaiTro.NHASI);
        assertThrows(BusinessException.class,
                () -> new DotDieuTriDAO().taoTuPhieuKham("PK000000000", "Điều trị tủy", LocalDate.now().plusDays(7), null, null));
    }
}
