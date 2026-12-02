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
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Gắn dịch vụ cho voucher (cần DB test)
 * [x] thêm và sửa voucher lưu đúng dịch vụ, đọc lại đúng; sửa thông tin riêng thì giữ dịch vụ
 * [x] dịch vụ sai -> không lưu cả voucher lẫn dịch vụ; danh sách trống bị chặn
 * [x] dịch vụ đã ngừng: không gắn mới, vẫn giữ được nếu đã gắn từ trước
 */
class VoucherDichVuDAOTest {

    private static final String TEN = "Voucher kiểm thử gắn dịch vụ";
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final VoucherDichVuDAO dao = new VoucherDichVuDAO();

    @BeforeAll
    static void chuanBi() {
        DaoTestSupport.yeuCauDatabaseTest();
    }

    @BeforeEach
    void taoDuLieu() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "INSERT INTO LoaiDichVu(maLoaiDV,tenLoaiDV,mucThueGTGT)"
                    + " VALUES('LDV97',N'Điều trị bệnh lý',0)");
            for (String ma : new String[]{"DV991", "DV992"}) {
                JdbcHelper.update(c, "INSERT INTO DichVu(maDV,maLoaiDV,tenDV,donGia,thoiLuong)"
                        + " VALUES(?,'LDV97',?,100000,30)", ma, "Dịch vụ kiểm thử " + ma);
            }
        }
        DaoTestSupport.dangNhap(VaiTro.QUANLY);
    }

    @AfterEach
    void don() throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maDV IN ('DV991','DV992')");
            JdbcHelper.update(c, "DELETE FROM Voucher WHERE tenVoucher=?", TEN);
            JdbcHelper.update(c, "DELETE FROM DichVu WHERE maDV IN ('DV991','DV992')");
            JdbcHelper.update(c, "DELETE FROM LoaiDichVu WHERE maLoaiDV='LDV97'");
        } finally {
            DaoTestSupport.dangXuat();
        }
    }

    private static Voucher voucher() {
        return new Voucher(null, TEN, false, new BigDecimal("10000"), BigDecimal.ZERO,
                LocalDate.now(), LocalDate.now().plusDays(10), true);
    }

    private static void ngungDichVu(String ma) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            JdbcHelper.update(c, "UPDATE DichVu SET trangThai=0 WHERE maDV=?", ma);
        }
    }

    @Test
    void themVaSua_docLaiDungDichVu_suaThongTinRiengThiGiuNguyen() {
        Voucher v = voucher();
        assertTrue(voucherDAO.them(v, List.of("DV991", "DV992", "DV991")));
        assertEquals(Set.of("DV991", "DV992"), dao.layMaDichVu(v.getMaVoucher()));

        assertTrue(voucherDAO.capNhat(v, List.of("DV992")));
        assertEquals(Set.of("DV992"), dao.layMaDichVu(v.getMaVoucher()));

        assertTrue(voucherDAO.capNhat(v));
        assertEquals(Set.of("DV992"), dao.layMaDichVu(v.getMaVoucher()));
    }

    @Test
    void dichVuSai_khongLuuPhanNao() {
        Voucher moi = voucher();
        assertThrows(BusinessException.class, () -> voucherDAO.them(moi, List.of("DV991", "DV990")));
        assertNull(moi.getMaVoucher());
        assertEquals(0, DaoTestSupport.dem("SELECT COUNT(*) FROM Voucher WHERE tenVoucher=?", TEN));
        assertThrows(BusinessException.class, () -> voucherDAO.them(moi, List.of()));

        assertTrue(voucherDAO.them(moi, List.of("DV991")));
        moi.setGiaGiam(new BigDecimal("20000"));
        assertThrows(BusinessException.class, () -> voucherDAO.capNhat(moi, List.of("DV990")));
        assertEquals(0, new BigDecimal("10000")
                .compareTo(voucherDAO.layTheoMa(moi.getMaVoucher()).getGiaGiam()));
        assertEquals(Set.of("DV991"), dao.layMaDichVu(moi.getMaVoucher()));
    }

    @Test
    void dichVuDaNgung_khongGanMoi_nhungGiuDuocNeuDaGan() throws SQLException {
        Voucher v = voucher();
        assertTrue(voucherDAO.them(v, List.of("DV991")));
        ngungDichVu("DV991");
        ngungDichVu("DV992");

        assertTrue(voucherDAO.capNhat(v, List.of("DV991")));
        assertThrows(BusinessException.class, () -> voucherDAO.capNhat(v, List.of("DV991", "DV992")));
        assertEquals(Set.of("DV991"), dao.layMaDichVu(v.getMaVoucher()));
    }
}
