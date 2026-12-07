package com.quanlynhakhoa.ui.dialog;

import static org.junit.jupiter.api.Assertions.*;

import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.LoaiDichVu;
import com.quanlynhakhoa.entity.enums.MucThue;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.exception.DataAccessException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class DlgDichVuTest {

    private DlgDichVu.NoiDung form;
    private final AtomicReference<DichVu> daGui = new AtomicReference<>();
    private final AtomicReference<DichVu> daLuu = new AtomicReference<>();
    private final AtomicBoolean daDong = new AtomicBoolean();

    private void taoForm(DlgDichVu.LuuDichVu luu) throws Exception {
        SwingUtilities.invokeAndWait(() -> form = new DlgDichVu.NoiDung(dv -> {
            daGui.set(dv);
            return luu.luu(dv);
        }, daLuu::set, () -> daDong.set(true)));
    }

    private void nhapHopLe() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            form.txtTenDV.setText("  Cạo vôi răng  ");
            form.txtDonGia.setText("300.000");
            form.spnThoiLuong.setValue(30);
            form.cboPhanLoaiThue.setSelectedIndex(1);
        });
    }

    private String loiKhiLuu() throws Exception {
        AtomicReference<String> loi = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            form.luuDichVu();
            loi.set(form.lblThongBao.getText());
        });
        return loi.get();
    }

    @Test
    void duLieuSai_canhBaoTheoTungTruong_vaKhongGoiLuu() throws Exception {
        taoForm(dv -> true);
        assertEquals("Vui lòng nhập tên dịch vụ.", loiKhiLuu());

        nhapHopLe();
        SwingUtilities.invokeAndWait(() -> form.txtDonGia.setText("0"));
        assertEquals("Đơn giá phải lớn hơn 0.", loiKhiLuu());
        SwingUtilities.invokeAndWait(() -> form.txtDonGia.setText("ba trăm"));
        assertEquals("Đơn giá phải là số tiền hợp lệ (VNĐ).", loiKhiLuu());

        nhapHopLe();
        SwingUtilities.invokeAndWait(() -> form.spnThoiLuong.setValue(0));
        assertEquals("Thời lượng dự kiến phải lớn hơn 0 phút.", loiKhiLuu());

        nhapHopLe();
        SwingUtilities.invokeAndWait(() -> form.cboPhanLoaiThue.setSelectedIndex(0));
        assertEquals("Vui lòng chọn phân loại thuế.", loiKhiLuu());

        nhapHopLe();
        SwingUtilities.invokeAndWait(() -> form.txtTenDV.setText("a".repeat(DichVu.TEN_TOI_DA + 1)));
        assertTrue(loiKhiLuu().startsWith("Tên dịch vụ tối đa"));

        assertNull(daGui.get(), "Dữ liệu sai thì không gọi DAO");
    }

    @Test
    void chonPhanLoai_hienMucThueTuongUng() throws Exception {
        taoForm(dv -> true);
        SwingUtilities.invokeAndWait(() -> {
            form.cboPhanLoaiThue.setSelectedIndex(1);
            assertTrue(form.lblMucThue.getText().contains("KCT"));
            form.cboPhanLoaiThue.setSelectedIndex(2);
            assertTrue(form.lblMucThue.getText().endsWith("5%"));
            form.cboPhanLoaiThue.setSelectedIndex(3);
            assertTrue(form.lblMucThue.getText().endsWith("10%"));
        });
    }

    @Test
    void hopLe_guiDungDuLieu_luuNgoaiEdt_vaBaoThanhCong() throws Exception {
        AtomicBoolean ngoaiEdt = new AtomicBoolean();
        taoForm(dv -> {
            ngoaiEdt.set(!SwingUtilities.isEventDispatchThread());
            dv.setMaDV("DV007");
            return true;
        });
        nhapHopLe();
        SwingUtilities.invokeAndWait(() -> {
            form.chkNhieuBuoi.setSelected(true);
            form.cboPhanLoaiThue.setSelectedIndex(3);
            form.luuDichVu();
        });
        choDen(() -> daLuu.get() != null);

        DichVu dv = daGui.get();
        assertTrue(ngoaiEdt.get());
        assertEquals("Cạo vôi răng", dv.getTenDV());
        assertEquals(0, new java.math.BigDecimal("300000").compareTo(dv.getDonGia()));
        assertEquals(30, dv.getThoiLuong());
        assertTrue(dv.isNhieuBuoi());
        assertEquals(LoaiDichVu.THAM_MY, dv.getLoaiDichVu().getTenLoaiDV());
        assertEquals(MucThue.THUE_10, dv.getLoaiDichVu().getMucThueGTGT());
        assertEquals("DV007", daLuu.get().getMaDV());
    }

    @Test
    void tenTrung_hienThongBaoDao_vaGiuForm() throws Exception {
        taoForm(dv -> {
            throw new BusinessException("Dịch vụ đã tồn tại. Vui lòng đổi tên dịch vụ.");
        });
        nhapHopLe();
        SwingUtilities.invokeAndWait(form::luuDichVu);
        choDen(() -> form.btnLuu.isEnabled());

        assertEquals("Dịch vụ đã tồn tại. Vui lòng đổi tên dịch vụ.", form.lblThongBao.getText());
        assertNull(daLuu.get());
        assertFalse(daDong.get());
    }

    @Test
    void loiDb_hienThongBaoChung() throws Exception {
        taoForm(dv -> {
            throw new DataAccessException("SQLState 08S01 chi tiết kỹ thuật", null);
        });
        nhapHopLe();
        SwingUtilities.invokeAndWait(form::luuDichVu);
        choDen(() -> form.btnLuu.isEnabled());

        assertEquals("Không thể lưu dữ liệu, vui lòng thử lại.", form.lblThongBao.getText());
    }

    // ---- Gợi ý lộ trình ----

    @Test
    void nutDong_huyThaoTac() throws Exception {
        taoForm(dv -> true);
        SwingUtilities.invokeAndWait(() -> form.btnDong.doClick());
        assertTrue(daDong.get());
        assertNull(daGui.get());
    }

    @Test
    void docDonGia_nhanNhieuCachNhap() {
        assertEquals(0, new java.math.BigDecimal("300000").compareTo(DlgDichVu.NoiDung.docDonGia("300.000")));
        assertEquals(0, new java.math.BigDecimal("300000").compareTo(DlgDichVu.NoiDung.docDonGia("300,000 ₫")));
        assertEquals(0, new java.math.BigDecimal("1500000").compareTo(DlgDichVu.NoiDung.docDonGia(" 1 500 000đ ")));
        assertNull(DlgDichVu.NoiDung.docDonGia("-5"));
        assertNull(DlgDichVu.NoiDung.docDonGia(""));
        assertNull(DlgDichVu.NoiDung.docDonGia("12a"));
    }

    private static void choDen(java.util.function.BooleanSupplier dieuKien) throws Exception {
        long timeout = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < timeout) {
            AtomicBoolean ok = new AtomicBoolean();
            SwingUtilities.invokeAndWait(() -> ok.set(dieuKien.getAsBoolean()));
            if (ok.get()) {
                return;
            }
            Thread.sleep(20);
        }
        fail("Hết thời gian chờ");
    }
}
