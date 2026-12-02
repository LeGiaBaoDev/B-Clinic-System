package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Chặn đổi vai trò của tài khoản đã tạo — cần database test (xem DaoTestSupport). */
class TaiKhoanDoiVaiTroDAOTest {

    private final TaiKhoanDAO dao = new TaiKhoanDAO();
    private String maNV;
    private String maTK;

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    /** Chèn thẳng một nha sĩ NS9xx để không làm tăng bộ đếm mã nhân viên. */
    @BeforeEach
    void taoDuLieu() {
        DaoTestSupport.dangNhap(VaiTro.QUANLY);
        int so;
        do {
            so = ThreadLocalRandom.current().nextInt(900, 1000);
        } while (DaoTestSupport.dem("SELECT COUNT(*) FROM NhanVien WHERE maNV=?", "NS" + so) > 0
                || DaoTestSupport.dem("SELECT COUNT(*) FROM TaiKhoan WHERE maTK=?", "TK" + so) > 0);
        maNV = "NS" + so;
        maTK = "TK" + so;
        String sdt = "03" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
        JdbcHelper.transaction(c -> {
            JdbcHelper.update(c, "INSERT INTO NhanVien(maNV,hoTenNV,gioiTinh,sdt,email,chuyenMon)"
                    + " VALUES(?,N'Nguyễn Văn Kiểm',1,?,?,N'Nha sĩ')", maNV, sdt, maNV.toLowerCase() + "@example.com");
            return JdbcHelper.update(c, "INSERT INTO TaiKhoan(maTK,maNV,tenTK,matKhau,vaiTro,trangThai)"
                    + " VALUES(?,?,?,'x','NHASI',1)", maTK, maNV, maNV);
        });
    }

    @AfterEach
    void don() {
        JdbcHelper.transaction(c -> {
            JdbcHelper.update(c, "DELETE FROM TaiKhoan WHERE maTK=?", maTK);
            return JdbcHelper.update(c, "DELETE FROM NhanVien WHERE maNV=?", maNV);
        });
        DaoTestSupport.dangXuat();
    }

    @Test
    void capNhatNhanVienVaTaiKhoan_doiVaiTro_baoLoiRoVaKhongLuuGi() {
        TaiKhoan tk = dao.layTheoMa(maTK);
        NhanVien nv = new NhanVien(tk.getNhanVien());
        nv.setHoTenNV("Trần Văn Đổi");
        nv.setChuyenMon("Lễ tân");
        tk.setVaiTro(VaiTro.LETAN);

        BusinessException ex = assertThrows(BusinessException.class, () -> dao.capNhatNhanVienVaTaiKhoan(nv, tk));

        assertEquals(TaiKhoanDAO.KHONG_DOI_VAI_TRO, ex.getMessage());
        TaiKhoan sau = dao.layTheoMa(maTK);
        assertEquals(VaiTro.NHASI, sau.getVaiTro());
        assertEquals("Nguyễn Văn Kiểm", sau.getNhanVien().getHoTenNV());
        assertEquals("Nha sĩ", sau.getNhanVien().getChuyenMon());
    }

    @Test
    void capNhat_doiSangTungVaiTroKhac_deuBiChan() {
        for (VaiTro moi : new VaiTro[]{VaiTro.LETAN, VaiTro.QUANLY}) {
            TaiKhoan tk = dao.layTheoMa(maTK);
            tk.setVaiTro(moi);

            BusinessException ex = assertThrows(BusinessException.class, () -> dao.capNhat(tk));

            assertEquals(TaiKhoanDAO.KHONG_DOI_VAI_TRO, ex.getMessage());
            assertEquals(VaiTro.NHASI, dao.layTheoMa(maTK).getVaiTro());
        }
    }

    @Test
    void doiVaiTroKemKhoaTaiKhoan_vanBiChanVaKhongKhoa() {
        TaiKhoan tk = dao.layTheoMa(maTK);
        tk.setVaiTro(VaiTro.LETAN);
        tk.setTrangThai(false);

        assertThrows(BusinessException.class, () -> dao.capNhat(tk));

        assertTrue(dao.layTheoMa(maTK).isTrangThai());
    }

    @Test
    void giuNguyenVaiTro_vanSuaThongTinVaKhoaMoDuoc() {
        TaiKhoan tk = dao.layTheoMa(maTK);
        NhanVien nv = new NhanVien(tk.getNhanVien());
        nv.setHoTenNV("Trần Văn Đạt");
        tk.setTrangThai(false);

        assertTrue(dao.capNhatNhanVienVaTaiKhoan(nv, tk));
        assertFalse(dao.layTheoMa(maTK).isTrangThai());
        assertEquals("Trần Văn Đạt", dao.layTheoMa(maTK).getNhanVien().getHoTenNV());

        tk.setTrangThai(true);
        assertTrue(dao.capNhatNhanVienVaTaiKhoan(nv, tk));
        assertTrue(dao.layTheoMa(maTK).isTrangThai());
    }

    @Test
    void taiKhoanKhongTonTai_baoKhongTimThay() {
        TaiKhoan tk = dao.layTheoMa(maTK);
        NhanVien nv = new NhanVien(tk.getNhanVien());
        tk.setMaTK("TK000");

        BusinessException ex = assertThrows(BusinessException.class, () -> dao.capNhatNhanVienVaTaiKhoan(nv, tk));

        assertEquals("Không tìm thấy tài khoản nhân viên.", ex.getMessage());
    }
}
