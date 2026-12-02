package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Thống kê doanh thu theo ngày, dịch vụ và kỳ, chỉ Quản lý; Lễ tân xem doanh
 * thu trong ngày.
 */
public class ThongKeDoanhThuDAO {

    /**
     * Doanh thu của một ngày theo hình thức thanh toán.
     */
    public record TheoNgay(LocalDate ngay, long soHoaDon, BigDecimal doanhThu,
            BigDecimal tienMat, BigDecimal chuyenKhoan) {

    }

    /**
     * Thống kê doanh thu theo từng ngày.
     */
    public List<TheoNgay> thongKe(LocalDate tu, LocalDate den) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            yeuCau(actor.vaiTro() == VaiTro.QUANLY || tu.equals(den),
                    "Lễ tân chỉ được xem doanh thu theo ngày.");
            return JdbcHelper.query(c, "SELECT CAST(hd.ngayThanhToan AS DATE),COUNT_BIG(*),"
                    + "SUM(hd.tongThanhToan),"
                    + "SUM(CASE WHEN hd.hinhThucThanhToan=? THEN hd.tongThanhToan ELSE 0 END),"
                    + "SUM(CASE WHEN hd.hinhThucThanhToan=? THEN hd.tongThanhToan ELSE 0 END)"
                    + " FROM HoaDon hd"
                    + " WHERE hd.trangThai=1 AND hd.ngayThanhToan>=? AND hd.ngayThanhToan<?"
                    + " GROUP BY CAST(hd.ngayThanhToan AS DATE)"
                    + " ORDER BY CAST(hd.ngayThanhToan AS DATE)",
                    r -> new TheoNgay(r.getObject(1, LocalDate.class), r.getLong(2),
                            r.getBigDecimal(3), r.getBigDecimal(4), r.getBigDecimal(5)),
                    HoaDon.TIEN_MAT, HoaDon.CHUYEN_KHOAN,
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
        });
    }

    /**
     * Số lượng và tiền trước giảm của một dịch vụ.
     */
    public record DichVuSuDung(String maDV, String tenDV, long soLuong, BigDecimal tienTruocGiam) {

    }

    /**
     * Tính tổng dịch vụ sau thuế, trước voucher.
     */
    public List<DichVuSuDung> dichVuSuDung(LocalDate tu, LocalDate den) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return JdbcHelper.query(c, "SELECT dv.maDV,dv.tenDV,SUM(CAST(ct.soLuong AS BIGINT)),"
                    + "SUM(ct.thanhTien+ROUND(ct.thanhTien*ct.mucThueGTGT/100,0))"
                    + " FROM ChiTietPhieuKham ct JOIN DichVu dv ON dv.maDV=ct.maDV"
                    + " JOIN HoaDon hd ON hd.maPK=ct.maPK"
                    + " WHERE hd.trangThai=1 AND hd.ngayThanhToan>=? AND hd.ngayThanhToan<?"
                    + " GROUP BY dv.maDV,dv.tenDV"
                    + " ORDER BY SUM(CAST(ct.soLuong AS BIGINT)) DESC,dv.maDV",
                    r -> new DichVuSuDung(r.getString(1), r.getString(2), r.getLong(3),
                            r.getBigDecimal(4)), tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
        });
    }

    /**
     * Doanh thu của hai kỳ và chênh lệch.
     */
    public record SoSanh(BigDecimal kyTruoc, BigDecimal kySau, BigDecimal chenhLech) {

    }

    /**
     * So sánh doanh thu hai kỳ.
     */
    public SoSanh soSanh(LocalDate tuTruoc, LocalDate denTruoc,
            LocalDate tuSau, LocalDate denSau) {
        BigDecimal truoc = thongKe(tuTruoc, denTruoc).stream()
                .map(TheoNgay::doanhThu).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sau = thongKe(tuSau, denSau).stream()
                .map(TheoNgay::doanhThu).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SoSanh(truoc, sau, sau.subtract(truoc));
    }

    /**
     * Kiểm tra khoảng ngày hợp lệ.
     */
    private static void khoangNgay(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null && !den.isBefore(tu), "Khoảng ngày không hợp lệ.");
    }

    /**
     * Báo lỗi nghiệp vụ khi điều kiện sai.
     */
    private static void yeuCau(boolean dieuKien, String message) {
        if (!dieuKien) {
            throw new BusinessException(message);
        }
    }

    // Báo cáo doanh thu: tiền hóa đơn lấy từ các tổng đã chốt trên HoaDon (trigger đồng bộ từ ChiTietHoaDon,
    // thuế tính sau giảm giá), không tính lại từ ChiTietPhieuKham: thực nhận = tongTienHang + tongThueGTGT - tongKhuyenMai.
    /**
     * Truy vấn CTE mỗi hóa đơn một dòng kèm tiền hàng, thuế, giảm giá, thực
     * nhận.
     */
    private static final String CTE_HOA_DON = """
            WITH HD AS (
                SELECT hd.maHD, hd.ngayLap, hd.ngayThanhToan, hd.trangThai,
                       hd.hinhThucThanhToan AS hinhThuc, kh.tenKH,
                       hd.tongTienHang AS tienHang, hd.tongThueGTGT AS thue,
                       hd.tongKhuyenMai AS giam, hd.tongThanhToan AS thucNhan
                FROM HoaDon hd
                JOIN PhieuKham pk ON pk.maPK = hd.maPK
                JOIN HoSoBenhAn hs ON hs.maHSBA = pk.maHSBA
                JOIN KhachHang kh ON kh.maKH = hs.maKH
            )
            """;

    /**
     * Tổng hợp doanh thu của một kỳ cho trang Báo cáo.
     */
    public record TongHopDoanhThu(long soHoaDon, BigDecimal tienHang, BigDecimal thueGTGT, BigDecimal giamGia,
            BigDecimal thucNhan, BigDecimal tienMat, BigDecimal chuyenKhoan) {

        /**
         * Tổng hợp rỗng cho kỳ không có hóa đơn.
         */
        public static final TongHopDoanhThu RONG = new TongHopDoanhThu(0, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    /**
     * Tổng hợp hóa đơn đã thanh toán trong khoảng ngày, chỉ Quản lý.
     */
    public TongHopDoanhThu tongHopDoanhThu(LocalDate tu, LocalDate den) {
        kiemTraKhoang(tu, den);
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return JdbcHelper.one(c, CTE_HOA_DON + """
                    SELECT COUNT_BIG(*), COALESCE(SUM(tienHang), 0), COALESCE(SUM(thue), 0),
                           COALESCE(SUM(giam), 0), COALESCE(SUM(thucNhan), 0),
                           COALESCE(SUM(CASE WHEN hinhThuc = ? THEN thucNhan END), 0),
                           COALESCE(SUM(CASE WHEN hinhThuc = ? THEN thucNhan END), 0)
                    FROM HD
                    WHERE trangThai = 1 AND ngayThanhToan >= ? AND ngayThanhToan < ?
                    """,
                    r -> new TongHopDoanhThu(r.getLong(1), r.getBigDecimal(2), r.getBigDecimal(3),
                            r.getBigDecimal(4), r.getBigDecimal(5), r.getBigDecimal(6), r.getBigDecimal(7)),
                    HoaDon.TIEN_MAT, HoaDon.CHUYEN_KHOAN, tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
        });
    }

    /**
     * Doanh thu thực nhận của một ngày trên biểu đồ.
     */
    public record DoanhThuMotNgay(LocalDate ngay, BigDecimal thucNhan) {

    }

    /**
     * Lấy doanh thu từng ngày trong khoảng, ngày trống là 0; chỉ Quản lý.
     */
    public List<DoanhThuMotNgay> doanhThuTungNgay(LocalDate tu, LocalDate den) {
        kiemTraKhoang(tu, den);
        Map<LocalDate, BigDecimal> theoNgay = JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            Map<LocalDate, BigDecimal> m = new HashMap<>();
            JdbcHelper.query(c, CTE_HOA_DON + """
                    SELECT CAST(ngayThanhToan AS DATE), SUM(thucNhan)
                    FROM HD
                    WHERE trangThai = 1 AND ngayThanhToan >= ? AND ngayThanhToan < ?
                    GROUP BY CAST(ngayThanhToan AS DATE)
                    """,
                    r -> m.put(r.getObject(1, LocalDate.class), r.getBigDecimal(2)),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
            return m;
        });
        List<DoanhThuMotNgay> ketQua = new ArrayList<>();
        for (LocalDate d = tu; !d.isAfter(den); d = d.plusDays(1)) {
            ketQua.add(new DoanhThuMotNgay(d, theoNgay.getOrDefault(d, BigDecimal.ZERO)));
        }
        return ketQua;
    }

    /**
     * Một hóa đơn trong trang doanh thu trong ngày của Lễ tân.
     */
    public record HoaDonTrongNgay(String maHD, LocalDateTime ngayLap, String tenKH, boolean daThanhToan,
            String hinhThuc, BigDecimal tongTien) {

    }

    /**
     * Doanh thu các hóa đơn lập trong ngày, gồm cả chưa thanh toán.
     */
    public record DoanhThuTrongNgay(LocalDate ngay, List<HoaDonTrongNgay> hoaDon,
            BigDecimal thuTienMat, BigDecimal thuChuyenKhoan) {

        /**
         * Tạo doanh thu trong ngày, tiền mặt và chuyển khoản cộng từ danh sách.
         */
        public DoanhThuTrongNgay(LocalDate ngay, List<HoaDonTrongNgay> hoaDon) {
            this(ngay, hoaDon, null, null);
        }

        public DoanhThuTrongNgay {
            hoaDon = List.copyOf(hoaDon);
        }

        /**
         * Đếm số hóa đơn.
         */
        public int soHoaDon() {
            return hoaDon.size();
        }

        /**
         * Tính tổng tiền mọi hóa đơn đã lập trong ngày.
         */
        public BigDecimal tamTinh() {
            return cong(h -> true);
        }

        /**
         * Tính tổng tiền đã thu.
         */
        public BigDecimal daThu() {
            return cong(HoaDonTrongNgay::daThanhToan);
        }

        /**
         * Tính tổng tiền chưa thu.
         */
        public BigDecimal chuaThu() {
            return cong(h -> !h.daThanhToan());
        }

        /**
         * Tính tiền mặt thực thu.
         */
        public BigDecimal tienMat() {
            return thuTienMat != null ? thuTienMat
                    : cong(h -> h.daThanhToan() && HoaDon.TIEN_MAT.equals(h.hinhThuc()));
        }

        /**
         * Tính chuyển khoản thực thu.
         */
        public BigDecimal chuyenKhoan() {
            return thuChuyenKhoan != null ? thuChuyenKhoan
                    : cong(h -> h.daThanhToan() && HoaDon.CHUYEN_KHOAN.equals(h.hinhThuc()));
        }

        /**
         * Cộng tiền các hóa đơn thỏa điều kiện.
         */
        private BigDecimal cong(java.util.function.Predicate<HoaDonTrongNgay> dieuKien) {
            return hoaDon.stream().filter(dieuKien).map(HoaDonTrongNgay::tongTien)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    /**
     * Lấy hóa đơn lập trong ngày, mới nhất trước; Lễ tân và Quản lý xem được.
     */
    public DoanhThuTrongNgay doanhThuTrongNgay(LocalDate ngay) {
        yeuCau(ngay != null, "Vui lòng chọn ngày xem.");
        return doanhThuTrongKhoang(ngay, ngay);
    }

    /**
     * Lấy doanh thu hóa đơn lập trong khoảng ngày.
     */
    public DoanhThuTrongNgay doanhThuTrongKhoang(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null, "Vui lòng chọn ngày xem.");
        yeuCau(!tu.isAfter(den), "Khoảng thời gian không hợp lệ.");
        LocalDate ngay = tu;
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            List<HoaDonTrongNgay> ds = JdbcHelper.query(c, CTE_HOA_DON + """
                    SELECT maHD, ngayLap, tenKH, trangThai, hinhThuc, thucNhan
                    FROM HD
                    WHERE ngayLap >= ? AND ngayLap < ?
                    ORDER BY ngayLap DESC, maHD DESC
                    """,
                    r -> new HoaDonTrongNgay(r.getString(1), r.getObject(2, LocalDateTime.class), r.getString(3),
                            r.getBoolean(4), r.getBoolean(4) ? r.getString(5) : null, r.getBigDecimal(6)),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
            BigDecimal[] thu = {BigDecimal.ZERO, BigDecimal.ZERO};
            JdbcHelper.query(c, "SELECT hinhThucThanhToan, SUM(soTienThu) FROM PhieuThu"
                    + " WHERE ngayThu >= ? AND ngayThu < ? GROUP BY hinhThucThanhToan",
                    r -> {
                        if (HoaDon.TIEN_MAT.equals(r.getString(1))) {
                            thu[0] = r.getBigDecimal(2);
                        } else if (HoaDon.CHUYEN_KHOAN.equals(r.getString(1))) {
                            thu[1] = r.getBigDecimal(2);
                        }
                        return null;
                    }, tu.atStartOfDay(), den.plusDays(1).atStartOfDay());
            return new DoanhThuTrongNgay(ngay, ds, thu[0], thu[1]);
        });
    }

    /**
     * Kiểm tra khoảng ngày hợp lệ cho báo cáo mới.
     */
    private static void kiemTraKhoang(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null, "Vui lòng chọn đủ ngày bắt đầu và ngày kết thúc.");
        yeuCau(!tu.isAfter(den), "Khoảng thời gian không hợp lệ: ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
    }

    /**
     * Cộng doanh thu từng ngày vào các cột biểu đồ.
     */
    public static BigDecimal[] tinhTongTheoCot(List<DoanhThuMotNgay> ds, int soCot,
            java.util.function.ToIntFunction<LocalDate> viTri) {
        BigDecimal[] cot = new BigDecimal[soCot];
        java.util.Arrays.fill(cot, BigDecimal.ZERO);
        for (DoanhThuMotNgay d : ds) {
            int i = viTri.applyAsInt(d.ngay());
            if (i >= 0 && i < soCot) {
                cot[i] = cot[i].add(d.thucNhan());
            }
        }
        return cot;
    }

    /**
     * Tính tổng doanh thu các ngày trong một đoạn.
     */
    public static BigDecimal tinhTongDoan(List<DoanhThuMotNgay> ds, int tu, int den) {
        BigDecimal tong = BigDecimal.ZERO;
        for (int i = tu; i < Math.min(den, ds.size()); i++) {
            tong = tong.add(ds.get(i).thucNhan());
        }
        return tong;
    }

    /**
     * Tính phần trăm thay đổi so với kỳ trước.
     */
    public static BigDecimal tinhPhanTramThayDoi(BigDecimal truoc, BigDecimal sau) {
        return sau.subtract(truoc).multiply(BigDecimal.valueOf(100))
                .divide(truoc.abs(), 1, java.math.RoundingMode.HALF_UP);
    }
}
