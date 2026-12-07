package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.Voucher;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Nhận biết voucher đã dùng (cần DB test)
 * [x] voucher nằm ở dòng hóa đơn là đã dùng, kể cả khi HoaDon.maVoucher để trống
 * [x] voucher đã dùng không sửa được, dữ liệu cũ giữ nguyên, vẫn vô hiệu hóa được
 * [x] voucher chưa dùng vẫn sửa được
 */
class VoucherDAOTest {

    private static final String DA_DUNG = "VC994";
    private static final String CHUA_DUNG = "VC995";

    private final VoucherDAO dao = new VoucherDAO();
    private String maKH;
    private String maHS;
    private String maPK;
    private String maHD;

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @BeforeEach
    void taoDuLieu() throws SQLException {
        int so = ThreadLocalRandom.current().nextInt(100_000, 1_000_000);
        maKH = "KH" + String.format("%05d", so % 100_000);
        maHS = "HS" + String.format("%05d", so % 100_000);
        maPK = "PK" + String.format("%09d", so);
        maHD = "HD" + String.format("%09d", so);
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "INSERT INTO LoaiDichVu(maLoaiDV,tenLoaiDV,mucThueGTGT)"
                    + " VALUES('LDV98',N'Điều trị bệnh lý',0)");
            JdbcHelper.update(c, "INSERT INTO DichVu(maDV,maLoaiDV,tenDV,donGia,thoiLuong)"
                    + " VALUES('DV994','LDV98',N'Dịch vụ kiểm thử voucher',100000,30)");
            for (String ma : new String[]{DA_DUNG, CHUA_DUNG}) {
                JdbcHelper.update(c, "INSERT INTO Voucher(maVoucher,tenVoucher,loaiGiam,giaGiam,ngayBatDau,ngayKetThuc)"
                        + " VALUES(?,N'Tên ban đầu',0,10000,?,?)",
                        ma, LocalDate.now().minusDays(1), LocalDate.now().plusDays(10));
            }
            JdbcHelper.update(c, "INSERT INTO KhachHang(maKH,tenKH,gioiTinh,sdt) VALUES(?,N'Khách kiểm thử',1,?)",
                    maKH, "09" + String.format("%08d", so));
            JdbcHelper.update(c, "INSERT INTO HoSoBenhAn(maHSBA,maKH) VALUES(?,?)", maHS, maKH);
            JdbcHelper.update(c, "INSERT INTO PhieuKham(maPK,maHSBA,maNV_LapPhieu) VALUES(?,?,?)",
                    maPK, maHS, DaoTestSupport.NV_LE_TAN);
            JdbcHelper.update(c, "INSERT INTO ChiTietPhieuKham(maPK,maDV,maNV_NhaSi,trieuChung,chanDoan,"
                    + "donViTinh,soLuong,donGia,mucThueGTGT)"
                    + " VALUES(?,'DV994',?,N'Đau răng',N'Sâu răng',N'Lần',1,100000,0)",
                    maPK, DaoTestSupport.NV_NHA_SI);
            HoaDonMau.lap(c, maHD, maPK, LocalDateTime.now());
            // Chỉ ghi voucher vào ChiTietHoaDon, cột HoaDon.maVoucher vẫn trống.
            HoaDonMau.giamGia(c, maHD, DA_DUNG, new BigDecimal("10000"));
        }
        DaoTestSupport.dangNhap(VaiTro.QUANLY);
    }

    @AfterEach
    void don() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            HoaDonMau.don(c, maPK);
            JdbcHelper.update(c, "DELETE FROM HoSoBenhAn WHERE maHSBA=?", maHS);
            JdbcHelper.update(c, "DELETE FROM KhachHang WHERE maKH=?", maKH);
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher IN (?,?)", DA_DUNG, CHUA_DUNG);
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE maVoucher IN (?,?)", DA_DUNG, CHUA_DUNG);
            JdbcHelper.update(c, "DELETE FROM DichVu WHERE maDV='DV994'");
            JdbcHelper.update(c, "DELETE FROM LoaiDichVu WHERE maLoaiDV='LDV98'");
        } finally {
            DaoTestSupport.dangXuat();
        }
    }

    @Test
    void layMaDaSuDung_theoChiTietHoaDon_keCaKhiHoaDonKhongGhiMa() {
        assertEquals(1, DaoTestSupport.dem(
                "SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND maVoucher IS NULL", maHD),
                "Điều kiện của test: mã chỉ nằm ở dòng hóa đơn");

        Set<String> daSuDung = dao.layMaDaSuDung();

        assertTrue(daSuDung.contains(DA_DUNG));
        assertFalse(daSuDung.contains(CHUA_DUNG));
    }

    @Test
    void capNhat_voucherDaDung_biChanVaGiuNguyen_vanVoHieuHoaDuoc() {
        Voucher v = dao.layTheoMa(DA_DUNG);
        v.setTenVoucher("Tên mới");

        assertThrows(BusinessException.class, () -> dao.capNhat(v));
        assertEquals("Tên ban đầu", dao.layTheoMa(DA_DUNG).getTenVoucher());

        assertTrue(dao.xoa(DA_DUNG));
        assertFalse(dao.layTheoMa(DA_DUNG).isTrangThai());
        assertTrue(dao.layMaDaSuDung().contains(DA_DUNG), "Vô hiệu hóa rồi vẫn là voucher đã dùng");
    }

    @Test
    void capNhat_voucherChuaDung_luuDuoc() {
        Voucher v = dao.layTheoMa(CHUA_DUNG);
        v.setTenVoucher("Tên mới");

        assertTrue(dao.capNhat(v));
        assertEquals("Tên mới", dao.layTheoMa(CHUA_DUNG).getTenVoucher());
    }
}
