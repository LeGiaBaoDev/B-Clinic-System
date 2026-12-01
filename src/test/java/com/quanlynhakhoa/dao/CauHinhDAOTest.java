package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** CauHinhDAO với bảng CauHinh của V6 — cần database test (xem DaoTestSupport). */
class CauHinhDAOTest {

    private final CauHinhDAO dao = new CauHinhDAO();

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    /** Trả bảng về giá trị V6 để không ảnh hưởng test lịch hẹn khác. */
    @AfterEach
    void datLai() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "UPDATE CauHinh SET giaTri=N'3' WHERE khoa=?", CauHinhDAO.NGUONG_HUY);
            JdbcHelper.update(c, "UPDATE CauHinh SET giaTri=N'09:30' WHERE khoa=?", CauHinhDAO.HET_KHUNG_DAU);
        }
        DaoTestSupport.dangXuat();
    }

    @Test
    void giaTriV6_trungMacDinh() {
        assertEquals(QuyDinhLichHen.macDinh(), dao.docQuyDinhLichHen());
    }

    @Test
    void quanLyDoi_docLaiThayNgay() {
        DaoTestSupport.dangNhap(VaiTro.QUANLY);

        dao.capNhat(CauHinhDAO.NGUONG_HUY, " 5 ");

        assertEquals(5, dao.docQuyDinhLichHen().nguongHuy());
    }

    @Test
    void giaTriSai_baoLoiVaKhongLuu() {
        DaoTestSupport.dangNhap(VaiTro.QUANLY);

        assertThrows(BusinessException.class, () -> dao.capNhat(CauHinhDAO.NGUONG_HUY, "ba"));
        assertThrows(BusinessException.class, () -> dao.capNhat(CauHinhDAO.HET_KHUNG_DAU, "18:00"));
        assertThrows(BusinessException.class, () -> dao.capNhat("lichhen.khongCo", "1"));

        assertEquals(QuyDinhLichHen.macDinh(), dao.docQuyDinhLichHen());
    }

    @Test
    void giaTriSaiTrongDb_dungMacDinh() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "UPDATE CauHinh SET giaTri=N'abc' WHERE khoa=?", CauHinhDAO.NGUONG_HUY);
        }

        assertEquals(QuyDinhLichHen.macDinh().nguongHuy(), dao.docQuyDinhLichHen().nguongHuy());
    }

    @Test
    void leTanVaNhaSi_khongDuocDoi() {
        DaoTestSupport.dangNhap(VaiTro.LETAN);
        assertThrows(BusinessException.class, () -> dao.capNhat(CauHinhDAO.NGUONG_HUY, "5"));
        DaoTestSupport.dangNhap(VaiTro.NHASI);
        assertThrows(BusinessException.class, () -> dao.capNhat(CauHinhDAO.NGUONG_HUY, "5"));

        assertEquals(3, dao.docQuyDinhLichHen().nguongHuy());
    }
}
