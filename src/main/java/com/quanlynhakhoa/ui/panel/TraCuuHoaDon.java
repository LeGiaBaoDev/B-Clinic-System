package com.quanlynhakhoa.ui.panel;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

import com.quanlynhakhoa.dao.HoaDonDAO;
import com.quanlynhakhoa.entity.HoSoBenhAn;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.entity.LichHen;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Bộ lọc tra cứu hóa đơn dùng chung cho trang "Hóa đơn". Không có giao diện,
 * không viết SQL: chỉ gọi API đọc của {@link HoaDonDAO} rồi lọc thêm trên máy.
 *
 * <p>
 * Cách dùng trong trang (chạy trong SwingWorker vì có truy vấn DB):</p>
 * <pre>
 * TraCuuHoaDon traCuu = new TraCuuHoaDon();
 * List&lt;TraCuuHoaDon.Dong&gt; ketQua = traCuu.tim(txtTimKiem.getText(), TraCuuHoaDon.TrangThai.TAT_CA, tuNgay, denNgay);
 * // mỗi dòng: dong.hoaDon(), dong.khachHang(), dong.tongThanhToan(), TraCuuHoaDon.tenTrangThai(dong.hoaDon())
 * // nút "Xem": new DlgChiTietHoaDon(SwingUtilities.getWindowAncestor(this), maHD).setVisible(true);
 * </pre>
 *
 * <p>
 * DAO tải dữ liệu danh sách và tổng tiền bằng một truy vấn theo khoảng
 * ngày/trạng thái. Lọc thêm mã, tên và số điện thoại trên kết quả, không truy
 * vấn lại từng hóa đơn.</p>
 */
public final class TraCuuHoaDon {

    /**
     * Bộ lọc trạng thái; {@code daTra} là giá trị gửi cho HoaDonDAO (null =
     * không lọc).
     */
    public enum TrangThai {
        TAT_CA("Tất cả", null),
        CHO_THANH_TOAN("Chờ thanh toán", Boolean.FALSE),
        DA_THANH_TOAN("Đã thanh toán", Boolean.TRUE);

        private final String ten;
        private final Boolean daTra;

        TrangThai(String ten, Boolean daTra) {
            this.ten = ten;
            this.daTra = daTra;
        }

        /**
         * Lấy tên hiển thị của trạng thái.
         */
        public String ten() {
            return ten;
        }

        /**
         * Lấy cờ đã thanh toán gửi cho DAO.
         */
        public Boolean daTra() {
            return daTra;
        }

        @Override
        public String toString() {
            return ten; // để đưa thẳng vào JComboBox
        }
    }

    /**
     * Một dòng kết quả: hóa đơn, khách hàng (có thể null nếu dữ liệu thiếu),
     * tổng phải thanh toán.
     */
    public record Dong(HoaDon hoaDon, KhachHang khachHang, BigDecimal tongThanhToan) {

    }

    /**
     * Hàm đọc của DAO; tách ra để test không cần DB.
     */
    @FunctionalInterface
    interface TimTheoNgay {

        List<HoaDon> tim(LocalDate tu, LocalDate den, Boolean daTra);
    }

    /**
     * Số ngày mặc định của bộ lọc khoảng ngày (tính cả hôm nay).
     */
    public static final int SO_NGAY_MAC_DINH = 30;

    private final TimTheoNgay timTheoNgay;
    private final Function<String, BigDecimal> tinhTongTien;
    private final HoaDonDAO danhSachDAO;

    /**
     * Tạo bộ tra cứu dùng DAO thật.
     */
    public TraCuuHoaDon() {
        danhSachDAO = new HoaDonDAO();
        timTheoNgay = null;
        tinhTongTien = null;
    }

    /**
     * Tạo bộ tra cứu với nguồn dữ liệu giả cho test.
     */
    TraCuuHoaDon(TimTheoNgay timTheoNgay, Function<String, BigDecimal> tinhTongTien) {
        danhSachDAO = null;
        this.timTheoNgay = Objects.requireNonNull(timTheoNgay);
        this.tinhTongTien = Objects.requireNonNull(tinhTongTien);
    }

    /**
     * Tìm hóa đơn theo từ khóa, trạng thái và khoảng ngày lập; DAO kiểm tra
     * quyền.
     */
    public List<Dong> tim(String tuKhoa, TrangThai trangThai, LocalDate tu, LocalDate den) {
        kiemTraKhoangNgay(tu, den);
        TrangThai loc = trangThai == null ? TrangThai.TAT_CA : trangThai;
        List<Dong> ketQua = new ArrayList<>();
        if (danhSachDAO != null) {
            for (HoaDonDAO.DongDanhSach d : danhSachDAO.layDanhSach(tu, den, loc.daTra())) {
                if (khop(d.hoaDon(), tuKhoa)) {
                    ketQua.add(new Dong(d.hoaDon(), d.khachHang(), d.tongThanhToan()));
                }
            }
            return ketQua;
        }
        for (HoaDon hd : timTheoNgay.tim(tu, den, loc.daTra())) {
            if (khop(hd, tuKhoa)) {
                // Tổng thanh toán = tiền dịch vụ + thuế từng dòng - giảm giá; DAO tính để khớp với lúc thu tiền.
                ketQua.add(new Dong(hd, khachHang(hd), tinhTongTien.apply(hd.getMaHD())));
            }
        }
        return ketQua;
    }

    /**
     * Một trang kết quả; tổng số và tổng tiền tính trên toàn bộ kết quả lọc.
     */
    public record Trang(List<Dong> dong, int trang, int soTrang, long tongSo, BigDecimal tongTien) {

    }

    /**
     * Như tim nhưng chỉ lấy một trang, đếm từ 0.
     */
    public Trang timTrang(String tuKhoa, TrangThai trangThai, LocalDate tu, LocalDate den, int trang, int kichThuoc) {
        kiemTraKhoangNgay(tu, den);
        TrangThai loc = trangThai == null ? TrangThai.TAT_CA : trangThai;
        if (danhSachDAO != null) {
            HoaDonDAO.TrangDanhSach t = danhSachDAO.layTrang(tu, den, loc.daTra(), tuKhoa, trang, kichThuoc);
            List<Dong> dong = new ArrayList<>();
            for (HoaDonDAO.DongDanhSach d : t.dong()) {
                dong.add(new Dong(d.hoaDon(), d.khachHang(), d.tongThanhToan()));
            }
            return new Trang(dong, t.trang(), t.soTrang(), t.tongSo(), t.tongTien());
        }
        // Đường dùng cho test (DAO giả): cắt trang trên máy.
        List<Dong> het = tim(tuKhoa, trangThai, tu, den);
        int soTrang = Math.max(1, (het.size() + kichThuoc - 1) / kichThuoc);
        int t = Math.min(Math.max(trang, 0), soTrang - 1);
        List<Dong> dong = het.subList(Math.min(t * kichThuoc, het.size()), Math.min((t + 1) * kichThuoc, het.size()));
        return new Trang(List.copyOf(dong), t, soTrang, het.size(),
                HoaDonDAO.tinhTongDanhSach(het.stream().map(Dong::tongThanhToan)));
    }

    /**
     * Kiểm tra khoảng ngày đủ hai đầu và đúng thứ tự.
     */
    public static void kiemTraKhoangNgay(LocalDate tu, LocalDate den) {
        if (tu == null || den == null) {
            throw new BusinessException("Vui lòng chọn đủ ngày bắt đầu và ngày kết thúc.");
        }
        if (tu.isAfter(den)) {
            throw new BusinessException("Khoảng ngày không hợp lệ: ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
        }
    }

    /**
     * Tính ngày bắt đầu mặc định của bộ lọc.
     */
    public static LocalDate tuNgayMacDinh(LocalDate homNay) {
        return homNay.minusDays(SO_NGAY_MAC_DINH - 1L);
    }

    /**
     * Kiểm tra hóa đơn có khớp từ khóa không, bỏ dấu và hoa thường.
     */
    public static boolean khop(HoaDon hd, String tuKhoa) {
        String tim = boDau(tuKhoa);
        if (tim.isEmpty()) {
            return true;
        }
        KhachHang kh = khachHang(hd);
        if (boDau(hd.getMaHD()).contains(tim)) {
            return true;
        }
        if (kh != null && boDau(kh.getTenKH()).contains(tim)) {
            return true;
        }
        if (kh != null && kh.getMaKH() != null && boDau(kh.getMaKH()).contains(tim)) {
            return true;
        }
        String soTim = tuKhoa.replaceAll("\\D", "");
        return kh != null && kh.getSdt() != null && !soTim.isEmpty() && kh.getSdt().replaceAll("\\D", "").contains(soTim);
    }

    /**
     * Lấy khách hàng của hóa đơn, thiếu dữ liệu thì trả null.
     */
    public static KhachHang khachHang(HoaDon hd) {
        PhieuKham pk = hd == null ? null : hd.getPhieuKham();
        if (pk == null) {
            return null;
        }
        LichHen lh = pk.getLichHen();
        if (lh != null && lh.getKhachHang() != null) {
            return lh.getKhachHang();
        }
        HoSoBenhAn hs = pk.getHoSoBenhAn();
        return hs == null ? null : hs.getKhachHang();
    }

    /**
     * Lấy chữ trạng thái hóa đơn.
     */
    public static String tenTrangThai(HoaDon hd) {
        return hd.isTrangThai() ? TrangThai.DA_THANH_TOAN.ten() : TrangThai.CHO_THANH_TOAN.ten();
    }

    /**
     * Chuẩn hóa chuỗi: chữ thường, bỏ dấu, gộp khoảng trắng.
     */
    static String boDau(String text) {
        if (text == null) {
            return "";
        }
        String khongDau = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D');
        return khongDau.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }
}
