package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HoaDonDAOTest {

    private final HoaDonDAO dao = new HoaDonDAO();
    private String maKH;
    private String maHS;
    private String maLLV;
    private String maLH;
    private String maPK;
    private String maHD;
    private final PhieuThuDAO phieuThuDAO = new PhieuThuDAO();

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
                    + " INSERT INTO LoaiDichVu(maLoaiDV,tenLoaiDV,mucThueGTGT)"
                    + " VALUES('LDV99',N'Điều trị bệnh lý',0.00)");
            JdbcHelper.update(c, "IF NOT EXISTS(SELECT 1 FROM DichVu WHERE maDV='DV999')"
                    + " INSERT INTO DichVu(maDV,maLoaiDV,tenDV,donGia,thoiLuong,trangThai)"
                    + " VALUES('DV999','LDV99',N'Dịch vụ kiểm thử UC025',100000,30,1)");
            JdbcHelper.update(c, "IF NOT EXISTS(SELECT 1 FROM DichVu WHERE maDV='DV998')"
                    + " INSERT INTO DichVu(maDV,maLoaiDV,tenDV,donGia,thoiLuong,trangThai)"
                    + " VALUES('DV998','LDV99',N'Vật tư kiểm thử UC025',200000,30,1)");
            JdbcHelper.update(c, "INSERT INTO KhachHang(maKH,tenKH,gioiTinh,ngaySinh,sdt,email,diaChi)"
                    + " VALUES(?,N'Khách kiểm thử UC025',0,'1990-01-01','0912345678',?,N'Test')",
                    maKH, maKH.toLowerCase() + "@example.com");
            JdbcHelper.update(c, "INSERT INTO HoSoBenhAn(maHSBA,maKH) VALUES(?,?)", maHS, maKH);
            JdbcHelper.update(c, "INSERT INTO LichLamViec(maLLV,maNV,ngayTruc,caTruc,gioBatDau,"
                    + "gioKetThuc,trangThai) VALUES(?,'NS001',CAST(SYSDATETIME() AS DATE),"
                    + "'CA_NGAY','07:00','17:30','DA_PHAN_CONG')", maLLV);
            JdbcHelper.update(c, "INSERT INTO LichHen(maLH,maKH,maNV,maDV,ngayGioHen,trangThai)"
                    + " VALUES(?,?,'NS001','DV999',DATEADD(HOUR,10,CAST(CAST(SYSDATETIME() AS DATE) AS DATETIME2)),'DA_DEN')",
                    maLH, maKH);
            JdbcHelper.update(c, "INSERT INTO PhieuKham(maPK,maHSBA,maLH,maNV_LapPhieu,ngayLap,trangThai)"
                    + " VALUES(?,?,?,'LT001',SYSDATETIME(),'DANG_KHAM')", maPK, maHS, maLH);
            JdbcHelper.update(c, "INSERT INTO ChiTietPhieuKham(maPK,maDV,maNV_NhaSi,trieuChung,chanDoan,"
                    + "donViTinh,soLuong,donGia,mucThueGTGT)"
                    + " VALUES(?,'DV999','NS001',N'Đau răng',N'Sâu răng',N'Lần',1,100000,0)", maPK);
            JdbcHelper.update(c, "INSERT INTO ChiTietPhieuKham(maPK,maDV,maNV_NhaSi,trieuChung,chanDoan,"
                    + "donViTinh,soLuong,donGia,mucThueGTGT)"
                    + " VALUES(?,'DV998','NS001',N'Vật tư',N'Phục hồi',N'Cái',1,200000,5)", maPK);
            JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='HOAN_TAT' WHERE maPK=?", maPK);
        }
        maHD = JdbcHelper.transaction(c -> dao.taoTuPhieuKham(c, maPK));
    }

    @AfterEach
    void don() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            HoaDonMau.don(c, maPK);
            JdbcHelper.update(c, "DELETE FROM LichHen WHERE maLH=?", maLH);
            JdbcHelper.update(c, "DELETE FROM LichLamViec WHERE maLLV=?", maLLV);
            JdbcHelper.update(c, "DELETE FROM HoSoBenhAn WHERE maHSBA=?", maHS);
            JdbcHelper.update(c, "DELETE FROM KhachHang WHERE maKH=?", maKH);
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher IN ('VC996','VC997','VC998','VC999')");
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE maVoucher IN ('VC996','VC997','VC998','VC999')");
            JdbcHelper.update(c, "DELETE FROM DichVu WHERE maDV IN ('DV998','DV999')");
            JdbcHelper.update(c, "DELETE FROM LoaiDichVu WHERE maLoaiDV='LDV99'");
        }
        DaoTestSupport.dangXuat();
    }

    @Test
    void thanhToanTienMat_tinhTienThoiVaCapNhatHoaDon() throws SQLException {
        BigDecimal thoi = dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"));

        assertEquals(0, new BigDecimal("190000").compareTo(thoi));
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND trangThai=1"
                + " AND maNV_ThuNgan='LT001' AND hinhThucThanhToan=N'Tiền mặt'", maHD));
        // Lịch hẹn được hoàn tất khi nha sĩ hoàn tất phiếu khám, thu tiền không đổi trạng thái lịch.
        assertEquals("DA_DEN", chuoi("SELECT trangThai FROM LichHen WHERE maLH=?", maLH));
        assertEquals(0, dao.tinhTongTien(maHD).compareTo(new BigDecimal("310000")));
    }

    @Test
    void thuHaiDot_motPhanRoiDaThanhToan() throws SQLException {
        phieuThuDAO.thuTien(maHD, new BigDecimal("100000"), HoaDon.TIEN_MAT, maHD + "-dot1", null);

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND trangThai=0 AND tongDaThu=100000"
                + " AND conNo=210000 AND trangThaiThanhToan=N'THANH_TOAN_MOT_PHAN' AND ngayThanhToan IS NULL", maHD));

        phieuThuDAO.thuTien(maHD, new BigDecimal("210000"), HoaDon.CHUYEN_KHOAN, maHD + "-dot2", null);

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND trangThai=1 AND conNo=0"
                + " AND trangThaiThanhToan=N'DA_THANH_TOAN' AND hinhThucThanhToan=N'Chuyển khoản'", maHD));
        assertEquals(2, phieuThuDAO.layTheoHoaDon(maHD).size());
    }

    @Test
    void thuTien_guiLaiCungKhoa_khongGhiTrung() {
        String khoa = maHD + "-dot1";
        String lanDau = phieuThuDAO.thuTien(maHD, new BigDecimal("100000"), HoaDon.TIEN_MAT, khoa, null).getMaPT();
        String lanHai = phieuThuDAO.thuTien(maHD, new BigDecimal("100000"), HoaDon.TIEN_MAT, khoa, null).getMaPT();

        assertEquals(lanDau, lanHai);
        assertEquals(1, phieuThuDAO.layTheoHoaDon(maHD).size());
    }

    @Test
    void thuTien_vuotCongNo_nemLoi() {
        phieuThuDAO.thuTien(maHD, new BigDecimal("100000"), HoaDon.TIEN_MAT, maHD + "-dot1", null);

        assertThrows(BusinessException.class, () -> phieuThuDAO.thuTien(maHD, new BigDecimal("210001"),
                HoaDon.TIEN_MAT, maHD + "-dot2", null));
        assertEquals(1, phieuThuDAO.layTheoHoaDon(maHD).size());
    }

    @Test
    void thanhToanLanHai_nemLoi() {
        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("310000"));

        assertThrows(BusinessException.class,
                () -> dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("310000")));
    }

    @Test
    void chuyenKhoan_phaiDungTongTien() {
        assertThrows(BusinessException.class,
                () -> dao.thanhToan(maHD, HoaDon.CHUYEN_KHOAN, new BigDecimal("300000")));

        assertNotNull(dao.thanhToan(maHD, HoaDon.CHUYEN_KHOAN, new BigDecimal("310000")));
    }

    @Test
    void voucherPhu100_chotDaThanhToanKhongTaoPhieuThu() throws SQLException {
        taoVoucher("VC996", true, "100", "999999999");
        BigDecimal thoi = dao.thanhToan(maHD, HoaDon.TIEN_MAT, BigDecimal.ZERO, "VC996");

        assertEquals(0, BigDecimal.ZERO.compareTo(thoi));
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND trangThai=1 AND tongThanhToan=0"
                + " AND trangThaiThanhToan='DA_THANH_TOAN' AND hinhThucThanhToan IS NOT NULL", maHD));
        assertEquals(0, dem("SELECT COUNT(*) FROM PhieuThu WHERE maHD=?", maHD));
    }

    @Test
    void voucher_apDungVaThanhToanTrongCungTransaction() throws SQLException {
        taoVoucher("VC999", true, "10", "50000");
        BigDecimal thoi = dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("300000"), "VC999");

        assertEquals(0, new BigDecimal("21000").compareTo(thoi));
        // Giảm 10% trên tiền hàng trước thuế (300.000) rồi mới tính thuế 5% của dòng 200.000.
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=30000"
                + " AND tongThueGTGT=9000 AND tongThanhToan=279000", maHD));
        // Từ V4, voucher được ghi trên từng dòng hóa đơn.
        assertEquals(2, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher='VC999'", maHD));
        assertEquals(0, new BigDecimal("30000").compareTo(tongGiam()));
    }

    @Test
    void voucher_coDinh_ganHaiDichVu_chiGiamMotLan() throws SQLException {
        taoVoucher("VC998", false, "30000", "30000");
        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), "VC998");

        // Cùng một mã gắn cho 2 dịch vụ nhưng chỉ giảm 30.000 một lần trên cả hóa đơn.
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=30000"
                + " AND tongThueGTGT=9000 AND tongThanhToan=279000", maHD));
        assertEquals(0, new BigDecimal("30000").compareTo(tongGiam()));
    }

    @Test
    void voucher_phanTram_chamMucGiamToiDa_motLan() throws SQLException {
        taoVoucher("VC997", true, "10", "25000");
        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), "VC997");

        // 10% của 300.000 là 30.000 nhưng mức giảm tối đa 25.000 chỉ áp một lần.
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=25000"
                + " AND tongThueGTGT=9167 AND tongThanhToan=284167", maHD));
        assertEquals(0, new BigDecimal("25000").compareTo(tongGiam()));
    }

    @Test
    void voucher_chonMaCuThe_khongTuChonMaKhac() throws SQLException {
        taoVoucher("VC999", true, "10", "50000");
        taoVoucher("VC998", false, "10000", "10000");
        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), "VC998");

        // Mã 10% tự động tốt hơn nhưng phải áp đúng mã người dùng chọn.
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=10000"
                + " AND tongThanhToan=299667", maHD));
        assertEquals(2, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher='VC998'", maHD));
        assertEquals(0, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher='VC999'", maHD));
    }

    @Test
    void layTheoPhieuKham_traVeHoaDonChuaThanhToan() {
        HoaDon hd = dao.layTheoPhieuKham(maPK);

        assertNotNull(hd);
        assertEquals(maHD, hd.getMaHD());
        assertNull(hd.getHinhThucThanhToan());
        assertTrue(!hd.isTrangThai());
    }

    @Test
    void xemTruoc_khopVoiDb_khiVoucherChiPhuMotDichVu() throws SQLException {
        // Mã chỉ gắn DV999: tiền giảm không được tính trên DV998, nên thuế 5% của DV998 giữ nguyên.
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher='VC996'");
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE maVoucher='VC996'");
            JdbcHelper.update(c, "INSERT INTO Voucher(maVoucher,tenVoucher,loaiGiam,giaGiam,"
                    + "giaTriGiamToiDa,ngayBatDau,ngayKetThuc,trangThai)"
                    + " VALUES('VC996',N'Giảm 30.000',0,30000,0,?,?,1)",
                    LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
            JdbcHelper.update(c, "INSERT INTO VoucherDichVu(maVoucher,maDV) VALUES('VC996','DV999')");
        }
        HoaDonDAO.DuLieuThanhToan duLieu = dao.taiDuLieuThanhToan(maHD);
        var vc = duLieu.voucher().stream()
                .filter(g -> g.voucher().getMaVoucher().equals("VC996"))
                .findFirst().orElseThrow();

        HoaDonDAO.XemTruocThanhToan xemTruoc =
                HoaDonDAO.tinhXemTruoc(duLieu, vc.voucher(), HoaDonDAO.CachChonVoucher.MA_CU_THE);

        assertEquals(0, new BigDecimal("30000").compareTo(xemTruoc.tienGiam()));
        assertEquals(1, xemTruoc.maVoucherDaAp().size());
        assertEquals("VC996", xemTruoc.maVoucherDaAp().get(0));
        // DV999 (0%) giảm 30.000, DV998 (5%) không giảm: thuế 10.000, tổng 280.000.
        assertEquals(0, new BigDecimal("280000").compareTo(xemTruoc.tongThanhToan()));

        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), "VC996");

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=30000"
                + " AND tongThueGTGT=10000 AND tongThanhToan=280000", maHD));
        // Xem trước và DB dùng cùng một cách tính.
        assertEquals(0, new BigDecimal("280000").compareTo(dao.tinhTongTien(maHD)));
        assertEquals(1, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maDV='DV999'"
                + " AND maVoucher='VC996' AND tienGiam=30000", maHD));
        assertEquals(1, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maDV='DV998'"
                + " AND maVoucher IS NULL AND tienGiam=0", maHD));
    }

    @Test
    void tuDong_chiChonMotMaCoTongGiamLonNhat() throws SQLException {
        // Hai mã phủ hai dịch vụ khác nhau: tự động chỉ được chọn một mã, không cộng dồn hai mã.
        taoVoucherChoDichVu("VC996", "DV999", false, "30000");
        taoVoucherChoDichVu("VC997", "DV998", false, "100000");
        HoaDonDAO.DuLieuThanhToan duLieu = dao.taiDuLieuThanhToan(maHD);

        HoaDonDAO.XemTruocThanhToan xemTruoc =
                HoaDonDAO.tinhXemTruoc(duLieu, null, HoaDonDAO.CachChonVoucher.TU_DONG);

        assertEquals(java.util.List.of("VC997"), xemTruoc.maVoucherDaAp());
        assertEquals(0, new BigDecimal("100000").compareTo(xemTruoc.tienGiam()));
        // DV998 giảm 100.000 nên thuế 5% còn 5.000; DV999 không chịu thuế.
        assertEquals(0, new BigDecimal("205000").compareTo(xemTruoc.tongThanhToan()));

        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), null,
                HoaDonDAO.CachChonVoucher.TU_DONG);

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=100000"
                + " AND tongThueGTGT=5000 AND tongThanhToan=205000", maHD));
        assertEquals(1, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher='VC997'", maHD));
        assertEquals(0, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher='VC996'", maHD));
    }

    @Test
    void tuDong_chonTheoTongPhaiTra_khongChiTheoSoTienGiam() throws SQLException {
        // VC996 giảm 30.000 nhưng vào dịch vụ 0% nên tổng trả là 280.000.
        // VC997 chỉ giảm 29.000 nhưng vào dịch vụ 5%, giảm thêm 1.450 thuế, tổng trả 279.550.
        taoVoucherChoDichVu("VC996", "DV999", false, "30000");
        taoVoucherChoDichVu("VC997", "DV998", false, "29000");
        HoaDonDAO.DuLieuThanhToan duLieu = dao.taiDuLieuThanhToan(maHD);

        HoaDonDAO.XemTruocThanhToan xemTruoc =
                HoaDonDAO.tinhXemTruoc(duLieu, null, HoaDonDAO.CachChonVoucher.TU_DONG);

        assertEquals(java.util.List.of("VC997"), xemTruoc.maVoucherDaAp());
        assertEquals(0, new BigDecimal("29000").compareTo(xemTruoc.tienGiam()));
        assertEquals(0, new BigDecimal("279550").compareTo(xemTruoc.tongThanhToan()));
    }

    @Test
    void khongApDung_khongTuGiam_duCoVoucherTot() throws SQLException {
        taoVoucher("VC996", true, "50", "100000");
        HoaDonDAO.DuLieuThanhToan duLieu = dao.taiDuLieuThanhToan(maHD);

        HoaDonDAO.XemTruocThanhToan xemTruoc =
                HoaDonDAO.tinhXemTruoc(duLieu, null, HoaDonDAO.CachChonVoucher.KHONG_AP_DUNG);

        assertEquals(0, BigDecimal.ZERO.compareTo(xemTruoc.tienGiam()));
        assertTrue(xemTruoc.maVoucherDaAp().isEmpty());
        assertEquals(0, new BigDecimal("310000").compareTo(xemTruoc.tongThanhToan()));

        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("400000"), null,
                HoaDonDAO.CachChonVoucher.KHONG_AP_DUNG);

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=0"
                + " AND tongThanhToan=310000 AND maVoucher IS NULL", maHD));
        assertEquals(0, dem("SELECT COUNT(*) FROM ChiTietHoaDon WHERE maHD=? AND maVoucher IS NOT NULL", maHD));
    }

    @Test
    void moLaiHoaDonDocDungMaVaSoDaLuu() throws SQLException {
        taoVoucher("VC996", false, "30000", "30000");
        HoaDonDAO.DuLieuThanhToan truoc = dao.taiDuLieuThanhToan(maHD);
        HoaDonDAO.XemTruocThanhToan xemTruoc =
                HoaDonDAO.tinhXemTruoc(truoc, null, HoaDonDAO.CachChonVoucher.TU_DONG);
        assertEquals(java.util.List.of("VC996"), xemTruoc.maVoucherDaAp());

        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("500000"), null,
                HoaDonDAO.CachChonVoucher.TU_DONG);

        assertEquals("VC996", chuoi("SELECT maVoucher FROM HoaDon WHERE maHD=?", maHD));
        HoaDonDAO.DuLieuThanhToan sau = dao.taiDuLieuThanhToan(maHD);
        HoaDonDAO.XemTruocThanhToan daLuu = HoaDonDAO.tomTatDaLuu(sau.dong());
        assertEquals(java.util.List.of("VC996"), daLuu.maVoucherDaAp());
        assertEquals(0, xemTruoc.tienHang().compareTo(daLuu.tienHang()));
        assertEquals(0, xemTruoc.tienThue().compareTo(daLuu.tienThue()));
        assertEquals(0, xemTruoc.tienGiam().compareTo(daLuu.tienGiam()));
        assertEquals(0, xemTruoc.tongThanhToan().compareTo(daLuu.tongThanhToan()));
        assertEquals(2, sau.dong().stream().filter(d -> "VC996".equals(d.maVoucher())).count());
    }

    @Test
    void daThuMotPhan_giuNguyenVoucher_vaKhongDoiDuoc() throws SQLException {
        taoVoucher("VC996", false, "30000", "30000");
        phieuThuDAO.thuTien(maHD, new BigDecimal("100000"), HoaDon.TIEN_MAT, maHD + "-dot1", null);
        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=30000"
                + " AND tongThanhToan=279000", maHD));

        assertThrows(BusinessException.class,
                () -> dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("200000"), "VC996"));
        assertEquals(1, phieuThuDAO.layTheoHoaDon(maHD).size());

        // Giữ nguyên khuyến mãi đã chốt khi thu nốt phần còn lại.
        dao.thanhToan(maHD, HoaDon.TIEN_MAT, new BigDecimal("200000"), null,
                HoaDonDAO.CachChonVoucher.GIU_NGUYEN);

        assertEquals(1, dem("SELECT COUNT(*) FROM HoaDon WHERE maHD=? AND tongKhuyenMai=30000"
                + " AND tongThanhToan=279000 AND tongDaThu=279000 AND trangThai=1", maHD));
        assertEquals("VC996", chuoi("SELECT maVoucher FROM HoaDon WHERE maHD=?", maHD));
    }

    private void taoVoucher(String ma, boolean phanTram, String giaGiam, String toiDa) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher=?", ma);
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE maVoucher=?", ma);
            JdbcHelper.update(c, "INSERT INTO Voucher(maVoucher,tenVoucher,loaiGiam,giaGiam,"
                    + "giaTriGiamToiDa,ngayBatDau,ngayKetThuc,trangThai)"
                    + " VALUES(?,?,?,?,?,?,?,1)",
                    ma, phanTram ? "Giảm 10%" : "Giảm tiền", phanTram ? 1 : 0,
                    new BigDecimal(giaGiam), new BigDecimal(toiDa),
                    LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
            JdbcHelper.update(c, "INSERT INTO VoucherDichVu(maVoucher,maDV)"
                    + " VALUES(?,?),(?,?)", ma, "DV999", ma, "DV998");
        }
    }

    private void taoVoucherChoDichVu(String ma, String maDV, boolean phanTram, String giaGiam)
            throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher=?", ma);
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE maVoucher=?", ma);
            JdbcHelper.update(c, "INSERT INTO Voucher(maVoucher,tenVoucher,loaiGiam,giaGiam,"
                    + "giaTriGiamToiDa,ngayBatDau,ngayKetThuc,trangThai)"
                    + " VALUES(?,?,?,?,0,?,?,1)",
                    ma, phanTram ? "Giảm theo phần trăm" : "Giảm tiền", phanTram ? 1 : 0,
                    new BigDecimal(giaGiam), LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
            JdbcHelper.update(c, "INSERT INTO VoucherDichVu(maVoucher,maDV) VALUES(?,?)", ma, maDV);
        }
    }

    private BigDecimal tongGiam() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection();
                var ps = c.prepareStatement("SELECT COALESCE(SUM(tienGiam),0) FROM ChiTietHoaDon WHERE maHD=?")) {
            ps.setString(1, maHD);
            try (var r = ps.executeQuery()) {
                r.next();
                return r.getBigDecimal(1);
            }
        }
    }

    @Test
    void layTrang_phanTrangODb_tuKhoaVaTongTinhTrenMoiTrang() {
        LocalDate hom = LocalDate.now();
        var theoMa = dao.layTrang(hom.minusDays(1), hom, null, maHD, 0, 8);
        assertEquals(1, theoMa.tongSo());
        assertEquals(1, theoMa.soTrang());
        assertEquals(maHD, theoMa.dong().getFirst().hoaDon().getMaHD());
        assertEquals(dao.tinhTongTien(maHD), theoMa.tongTien());

        var moi = dao.layTrang(hom.minusDays(1), hom, null, "", 0, 1);
        assertEquals(1, moi.dong().size(), "Mỗi trang đúng kích thước");
        assertEquals(moi.tongSo(), moi.soTrang(), "Kích thước 1: số trang = tổng số hóa đơn");
        var vuot = dao.layTrang(hom.minusDays(1), hom, null, "", 9999, 1);
        assertEquals(moi.soTrang() - 1, vuot.trang(), "Trang vượt cuối lùi về trang cuối");
        assertEquals(1, vuot.dong().size());
        assertTrue(dao.layTrang(hom.minusDays(1), hom, null, "KHONGCOAI%_[", 0, 8).dong().isEmpty());
    }

    private static int dem(String sql, String ma) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection();
                var ps = c.prepareStatement(sql)) {
            ps.setString(1, ma);
            try (var r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    private static String chuoi(String sql, String ma) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection();
                var ps = c.prepareStatement(sql)) {
            ps.setString(1, ma);
            try (var r = ps.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }
}
