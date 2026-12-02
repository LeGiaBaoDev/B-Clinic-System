package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.ChiTietPhieuKham;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Răng số trên dòng điều trị: số lượng bằng số răng và hóa đơn chụp răng vào tên dòng. */
class ChiTietPhieuKhamRangSoTest {

    private String maKH, maHS, maLLV, maLH, maPK;

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @BeforeEach
    void taoDuLieu() throws SQLException {
        DaoTestSupport.dangNhap(VaiTro.LETAN);
        int so = ThreadLocalRandom.current().nextInt(100_000, 1_000_000);
        maKH = "KH" + String.format("%05d", so % 100_000);
        maHS = "HS" + String.format("%05d", (so + 1) % 100_000);
        maLLV = "LLV" + String.format("%05d", (so + 2) % 100_000);
        maLH = "LH" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"))
                + String.format("%03d", so % 1000);
        maPK = "PK" + String.format("%09d", so);
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "IF NOT EXISTS(SELECT 1 FROM LoaiDichVu WHERE maLoaiDV='LDV99')"
                    + " INSERT INTO LoaiDichVu(maLoaiDV,tenLoaiDV,mucThueGTGT) VALUES('LDV99',N'Điều trị bệnh lý',0.00)");
            JdbcHelper.update(c, "IF NOT EXISTS(SELECT 1 FROM DichVu WHERE maDV='DV997')"
                    + " INSERT INTO DichVu(maDV,maLoaiDV,tenDV,donGia,thoiLuong,trangThai)"
                    + " VALUES('DV997','LDV99',N'Trám răng thử',350000,30,1)");
            JdbcHelper.update(c, "INSERT INTO KhachHang(maKH,tenKH,gioiTinh,ngaySinh,sdt,email,diaChi)"
                    + " VALUES(?,N'Khách răng số',0,'1990-01-01','0912345679',?,N'Test')",
                    maKH, maKH.toLowerCase() + "@example.com");
            JdbcHelper.update(c, "INSERT INTO HoSoBenhAn(maHSBA,maKH) VALUES(?,?)", maHS, maKH);
            JdbcHelper.update(c, "INSERT INTO LichLamViec(maLLV,maNV,ngayTruc,caTruc,gioBatDau,gioKetThuc,trangThai)"
                    + " VALUES(?,'NS001',CAST(SYSDATETIME() AS DATE),'CA_NGAY','07:00','17:30','DA_PHAN_CONG')", maLLV);
            JdbcHelper.update(c, "INSERT INTO LichHen(maLH,maKH,maNV,maDV,ngayGioHen,trangThai)"
                    + " VALUES(?,?,'NS001','DV997',DATEADD(HOUR,10,CAST(CAST(SYSDATETIME() AS DATE) AS DATETIME2)),'DA_DEN')",
                    maLH, maKH);
            JdbcHelper.update(c, "INSERT INTO PhieuKham(maPK,maHSBA,maLH,maNV_LapPhieu,ngayLap,trangThai)"
                    + " VALUES(?,?,?,'LT001',SYSDATETIME(),'DANG_KHAM')", maPK, maHS, maLH);
        }
        DaoTestSupport.dangNhap(VaiTro.NHASI);
    }

    @AfterEach
    void don() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            HoaDonMau.don(c, maPK);
            JdbcHelper.update(c, "DELETE FROM LichHen WHERE maLH=?", maLH);
            JdbcHelper.update(c, "DELETE FROM LichLamViec WHERE maLLV=?", maLLV);
            JdbcHelper.update(c, "DELETE FROM HoSoBenhAn WHERE maHSBA=?", maHS);
            JdbcHelper.update(c, "DELETE FROM KhachHang WHERE maKH=?", maKH);
            JdbcHelper.update(c, "DELETE FROM DichVu WHERE maDV='DV997'");
            JdbcHelper.update(c, "DELETE FROM LoaiDichVu WHERE maLoaiDV='LDV99'");
        }
        DaoTestSupport.dangXuat();
    }

    private ChiTietPhieuKham dong(String rangSo, int soLuong) {
        PhieuKham pk = new PhieuKham();
        pk.setMaPK(maPK);
        ChiTietPhieuKham ct = new ChiTietPhieuKham(0, "Đau", "Sâu răng", new BigDecimal("350000"), soLuong, "Răng",
                BigDecimal.ZERO, null, pk, new DichVu(),
                new com.quanlynhakhoa.entity.NhanVien("NS001", "Nha sĩ thử", true, "0398682230", "kiemthu@example.com", "Kiểm thử"));
        ct.getDichVu().setMaDV("DV997");
        ct.setRangSo(rangSo);
        ct.setTinhTrangRang("Sâu răng");
        return ct;
    }

    private String ghiLoiMotChuoi(String sql) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            return JdbcHelper.one(c, sql, r -> r.getString(1), maPK);
        }
    }

    @Test
    void luuRangSo_chuanHoaVaSoLuongBangSoRang() throws SQLException {
        new ChiTietPhieuKhamDAO().them(dong("R17, 16 ,26", 3));

        assertEquals("16,17,26", ghiLoiMotChuoi("SELECT rangSo FROM ChiTietPhieuKham WHERE maPK=?"));
        assertEquals("Sâu răng", ghiLoiMotChuoi("SELECT tinhTrangRang FROM ChiTietPhieuKham WHERE maPK=?"));
    }

    @Test
    void soLuongKhacSoRang_nemLoi() {
        assertThrows(BusinessException.class, () -> new ChiTietPhieuKhamDAO().them(dong("16,17", 1)));
    }

    @Test
    void rangSaiHeFdi_nemLoi() {
        assertThrows(BusinessException.class, () -> new ChiTietPhieuKhamDAO().them(dong("19", 1)));
    }

    @Test
    void hoaDon_chupRangVaoTenDong() throws SQLException {
        new ChiTietPhieuKhamDAO().them(dong("16,17", 2));
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='HOAN_TAT' WHERE maPK=?", maPK);
            DaoTestSupport.dangNhap(VaiTro.LETAN);
            String maHD = JdbcHelper.transaction(cc -> new HoaDonDAO().taoTuPhieuKham(cc, maPK));

            String ten = JdbcHelper.one(c, "SELECT tenDichVu FROM ChiTietHoaDon WHERE maHD=?",
                    r -> r.getString(1), maHD);
            assertEquals("Trám răng thử (R16, 17)", ten);
            assertEquals("2", JdbcHelper.one(c, "SELECT CAST(soLuong AS VARCHAR(10)) FROM ChiTietHoaDon WHERE maHD=?",
                    r -> r.getString(1), maHD));
        }
    }

    @Test
    void rangConLai_luuChuanHoa_vaKhongTinhVaoSoLuong() throws SQLException {
        ChiTietPhieuKham ct = dong("16,17", 2);
        ct.setRangConLai("27, 26");
        new ChiTietPhieuKhamDAO().them(ct);

        assertEquals("26,27", ghiLoiMotChuoi("SELECT rangConLai FROM ChiTietPhieuKham WHERE maPK=?"));
        assertEquals("2", ghiLoiMotChuoi("SELECT CAST(soLuong AS VARCHAR(10)) FROM ChiTietPhieuKham WHERE maPK=?"));
    }

    @Test
    void rangConLaiTrungRangHomNay_nemLoi() {
        ChiTietPhieuKham ct = dong("16,17", 2);
        ct.setRangConLai("17,26");
        assertThrows(BusinessException.class, () -> new ChiTietPhieuKhamDAO().them(ct));
    }

    @Test
    void rangConLaiKhongCoRangHomNay_nemLoi() {
        ChiTietPhieuKham ct = dong(null, 1);
        ct.setRangConLai("26");
        assertThrows(BusinessException.class, () -> new ChiTietPhieuKhamDAO().them(ct));
    }

    @Test
    void banNhap_luuDocLaiVaTraVeChoKham() throws SQLException {
        PhieuKhamDAO dao = new PhieuKhamDAO();
        dao.luuBanNhap(maPK, "trieuChung=Dau\\ rang\n");
        assertEquals("trieuChung=Dau\\ rang\n", ghiLoiMotChuoi("SELECT banNhap FROM PhieuKham WHERE maPK=?"));

        dao.datLaiChoKham(maPK);
        assertEquals("CHO_KHAM", ghiLoiMotChuoi("SELECT trangThai FROM PhieuKham WHERE maPK=?"));
        assertEquals("trieuChung=Dau\\ rang\n", ghiLoiMotChuoi("SELECT banNhap FROM PhieuKham WHERE maPK=?"));

        dao.luuBanNhap(maPK, "");
        assertEquals(null, ghiLoiMotChuoi("SELECT banNhap FROM PhieuKham WHERE maPK=?"));
    }

    @Test
    void tiepNhanVoiTienSu_noiVaoHoSo() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "DELETE FROM PhieuKham WHERE maPK=?", maPK);
            JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_DAT' WHERE maLH=?", maLH);
            JdbcHelper.update(c, "UPDATE HoSoBenhAn SET tienSuBenh=N'Cao huyết áp' WHERE maHSBA=?", maHS);
            DaoTestSupport.dangNhap(VaiTro.LETAN);
            String moi = new PhieuKhamDAO().taoTuLichHen(maLH, " Dị ứng penicillin ").getMaPK();
            DaoTestSupport.dangNhap(VaiTro.NHASI);
            try {
                assertEquals("Cao huyết áp\nDị ứng penicillin",
                        JdbcHelper.one(c, "SELECT REPLACE(tienSuBenh,CHAR(10),NCHAR(10)) FROM HoSoBenhAn WHERE maHSBA=?",
                                r -> r.getString(1), maHS));
            } finally {
                HoaDonMau.don(c, moi);
            }
        }
    }

    @Test
    void hoanTat_loiTaiKham_khongHoanTatPhieu() throws SQLException {
        PhieuKham pk = new PhieuKham();
        pk.setMaPK(maPK);
        pk.setLamSang(new PhieuKham.LamSang("Đau", "Sâu răng", null, java.time.LocalDate.now().plusDays(7), null,
                null, null, null, null));
        // giờ hẹn nằm trong quá khứ nên bước tái khám lỗi, cả phiếu phải quay lại như cũ
        var taiKham = new PhieuKhamDAO.TaiKham(LocalDateTime.now().minusDays(1), null, null, null);
        assertThrows(BusinessException.class,
                () -> new PhieuKhamDAO().hoanTatPhieuKham(pk, java.util.List.of(dong("16", 1)), taiKham));

        assertEquals("DANG_KHAM", ghiLoiMotChuoi("SELECT trangThai FROM PhieuKham WHERE maPK=?"));
        assertEquals("0", ghiLoiMotChuoi("SELECT CAST(COUNT(*) AS VARCHAR(10)) FROM ChiTietPhieuKham WHERE maPK=?"));
        assertEquals("0", ghiLoiMotChuoi("SELECT CAST(COUNT(*) AS VARCHAR(10)) FROM HoaDon WHERE maPK=?"));
    }

    @Test
    void datTuPhieuChuaHoanTat_nemLoi() {
        assertThrows(BusinessException.class, () -> new DotDieuTriDAO()
                .taoTuPhieuKham(maPK, "Điều trị", java.time.LocalDate.now().plusDays(7), null, null));
    }

    @Test
    void huyTiepNhan_xoaPhieuVaTraLichVeDaDat() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='CHO_KHAM' WHERE maPK=?", maPK);
        }
        DaoTestSupport.dangNhap(VaiTro.LETAN);
        new PhieuKhamDAO().huyTiepNhan(maPK);
        assertEquals(null, ghiLoiMotChuoi("SELECT maPK FROM PhieuKham WHERE maPK=?"));
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            assertEquals("DA_DAT", JdbcHelper.one(c, "SELECT trangThai FROM LichHen WHERE maLH=?", r -> r.getString(1), maLH));
        }
    }

    @Test
    void huyTiepNhan_phieuDangKham_nemLoi() {
        DaoTestSupport.dangNhap(VaiTro.LETAN);
        assertThrows(BusinessException.class, () -> new PhieuKhamDAO().huyTiepNhan(maPK));
    }
}
