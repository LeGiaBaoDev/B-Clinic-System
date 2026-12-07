package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.KhuyenMaiHoaDon;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.ChiTietHoaDon;
import com.quanlynhakhoa.entity.HoSoBenhAn;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.Voucher;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Truy vấn và lập hóa đơn từ phiếu khám đã hoàn tất, áp khuyến mãi, thanh toán.
 */
public class HoaDonDAO {

    /**
     * Một dòng danh sách hóa đơn kèm khách hàng và tổng tiền.
     */
    public record DongDanhSach(HoaDon hoaDon, KhachHang khachHang, BigDecimal tongThanhToan) {

    }

    /**
     * Cách chọn voucher khi xem trước hoặc thanh toán.
     */
    public enum CachChonVoucher {
        /**
         * Tự chọn một mã cho tổng phải trả thấp nhất (đã gồm thuế).
         */
        TU_DONG,
        /**
         * Chỉ áp đúng mã người dùng chọn.
         */
        MA_CU_THE,
        /**
         * Không áp dụng mã nào; xóa giảm giá đã có trên hóa đơn chưa thu.
         */
        KHONG_AP_DUNG,
        /**
         * Giữ nguyên khuyến mãi đã chốt (hóa đơn đã thu một phần).
         */
        GIU_NGUYEN
    }

    /**
     * Một dòng hóa đơn đã chụp trong ChiTietHoaDon.
     */
    public record DongHoaDon(int maCTHD, String maDV, String tenDichVu, String donViTinh,
            int soLuong, BigDecimal donGia, BigDecimal thueSuatGTGT,
            BigDecimal tienHang, BigDecimal tienGiam, BigDecimal tienGTGT, BigDecimal thanhTien,
            String maVoucher, String tenKhuyenMai, int phienBanCongThuc) {

    }

    /**
     * Voucher đang hiệu lực và phủ ít nhất một dịch vụ của hóa đơn.
     */
    public record VoucherGoiY(Voucher voucher, List<String> maDichVu) {

    }

    /**
     * Dữ liệu màn thanh toán tải một lần: dòng hóa đơn + voucher phù hợp.
     */
    public record DuLieuThanhToan(List<DongHoaDon> dong, List<VoucherGoiY> voucher) {

    }

    /**
     * Một dòng sau khi tính giảm và thuế theo cách của DB.
     */
    public record DongXemTruoc(int maCTHD, String maDV, String tenDichVu, String donViTinh,
            int soLuong, BigDecimal donGia, BigDecimal thueSuatGTGT, BigDecimal tienHang,
            BigDecimal tienGiam, BigDecimal tienGTGT, BigDecimal thanhTien, String maVoucher) {

    }

    /**
     * Số hiển thị trên màn thanh toán, tính bằng cùng một hàm với lúc ghi DB.
     */
    public record XemTruocThanhToan(List<DongXemTruoc> dong, BigDecimal tienHang, BigDecimal tienThue,
            BigDecimal tienGiam, BigDecimal tongThanhToan, BigDecimal doanhSoKCT, BigDecimal thue5,
            BigDecimal thue10, List<String> maVoucherDaAp) {

    }

    /**
     * Cặp dịch vụ và voucher phủ dịch vụ đó.
     */
    private record CapVoucher(String maDV, Voucher voucher) {

    }

    /**
     * Lấy danh sách hóa đơn trong khoảng ngày bằng một truy vấn, cho Quản lý và
     * Lễ tân.
     */
    public List<DongDanhSach> layDanhSach(LocalDate tu, LocalDate den, Boolean daTra) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return JdbcHelper.query(c, """
                    SELECT hd.maHD,hd.ngayLap,hd.trangThai,hd.tongKhuyenMai,hd.tongTienHang,hd.tongThueGTGT,hd.tongThanhToan,hd.tongDaThu,
                           hd.tenKhachHang,hd.sdtKhachHang,hd.diaChiKhachHang,
                           kh.maKH,kh.tenKH,kh.ngaySinh,kh.gioiTinh,kh.sdt,kh.diaChi,kh.email,
                           hs.maHSBA,pk.maPK,
                           hd.tongThanhToan AS tong
                    FROM HoaDon hd
                    JOIN PhieuKham pk ON pk.maPK=hd.maPK
                    JOIN HoSoBenhAn hs ON hs.maHSBA=pk.maHSBA
                    JOIN KhachHang kh ON kh.maKH=hs.maKH
                    WHERE hd.ngayLap>=? AND hd.ngayLap<? AND (? IS NULL OR hd.trangThai=?)
                    ORDER BY hd.ngayLap DESC
                    """, r -> {
                KhachHang kh = KhachHang.tuDuLieu(r.getString("maKH"), r.getString("tenKH"),
                        r.getObject("ngaySinh", LocalDate.class), r.getBoolean("gioiTinh"),
                        r.getString("sdt"), r.getString("diaChi"), r.getString("email"));
                PhieuKham pk = new PhieuKham();
                pk.setMaPK(r.getString("maPK"));
                pk.setHoSoBenhAn(new HoSoBenhAn(r.getString("maHSBA"), null, kh));
                HoaDon hd = new HoaDon();
                hd.setMaHD(r.getString("maHD"));
                hd.setNgayLap(r.getObject("ngayLap", LocalDateTime.class));
                hd.setTongKhuyenMai(r.getBigDecimal("tongKhuyenMai"));
                hd.setPhieuKham(pk);
                hd.setTrangThai(r.getBoolean("trangThai"));
                hd = HoaDon.tuDuLieuTaiChinh(hd, kh, r.getString("tenKhachHang"), r.getString("sdtKhachHang"), r.getString("diaChiKhachHang"),
                        r.getBigDecimal("tongTienHang"), r.getBigDecimal("tongThueGTGT"), r.getBigDecimal("tongKhuyenMai"),
                        r.getBigDecimal("tongThanhToan"), r.getBigDecimal("tongDaThu"));
                return new DongDanhSach(hd, kh, r.getBigDecimal("tong"));
            }, tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), daTra, daTra);
        });
    }

    /**
     * Một trang danh sách: {@code tongSo}/{@code tongTien} tính trên toàn bộ
     * kết quả lọc, không chỉ trang này.
     */
    public record TrangDanhSach(List<DongDanhSach> dong, int trang, int soTrang, long tongSo, BigDecimal tongTien) {

    }

    /**
     * Lấy một trang danh sách hóa đơn, lọc theo ngày, trạng thái và từ khóa;
     * trang đếm từ 0.
     */
    public TrangDanhSach layTrang(LocalDate tu, LocalDate den, Boolean daTra, String tuKhoa, int trang, int kichThuoc) {
        khoangNgay(tu, den);
        yeuCau(kichThuoc > 0, "Kích thước trang không hợp lệ.");
        String tk = tuKhoa == null ? "" : tuKhoa.trim();
        String mau = "%" + tk.replace("[", "[[]").replace("%", "[%]").replace("_", "[_]") + "%";
        String so = tk.replaceAll("\\D", "");
        String mauSo = "%" + so + "%";
        String tu_ = "FROM HoaDon hd JOIN PhieuKham pk ON pk.maPK=hd.maPK JOIN HoSoBenhAn hs ON hs.maHSBA=pk.maHSBA"
                + " JOIN KhachHang kh ON kh.maKH=hs.maKH"
                + " WHERE hd.ngayLap>=? AND hd.ngayLap<? AND (? IS NULL OR hd.trangThai=?)"
                + " AND (?='' OR hd.maHD COLLATE Latin1_General_100_CI_AI LIKE ? OR kh.tenKH COLLATE Latin1_General_100_CI_AI LIKE ?"
                + " OR kh.maKH COLLATE Latin1_General_100_CI_AI LIKE ?"
                + " OR (?<>'' AND REPLACE(REPLACE(REPLACE(kh.sdt,' ',''),'.',''),'-','') LIKE ?))";
        Object[] loc = {tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), daTra, daTra, tk, mau, mau, mau, so, mauSo};
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            Object[] tong = JdbcHelper.one(c, "SELECT COUNT(*),COALESCE(SUM(hd.tongThanhToan),0) " + tu_,
                    r -> new Object[]{r.getLong(1), r.getBigDecimal(2)}, loc);
            long tongSo = (Long) tong[0];
            int soTrang = (int) Math.max(1, (tongSo + kichThuoc - 1) / kichThuoc);
            int t = Math.min(Math.max(trang, 0), soTrang - 1);
            Object[] tham = java.util.Arrays.copyOf(loc, loc.length + 2);
            tham[loc.length] = (long) t * kichThuoc;
            tham[loc.length + 1] = kichThuoc;
            List<DongDanhSach> dong = JdbcHelper.query(c, """
                    SELECT hd.maHD,hd.ngayLap,hd.trangThai,hd.tongKhuyenMai,hd.tongTienHang,hd.tongThueGTGT,hd.tongThanhToan,hd.tongDaThu,
                           hd.tenKhachHang,hd.sdtKhachHang,hd.diaChiKhachHang,
                           kh.maKH,kh.tenKH,kh.ngaySinh,kh.gioiTinh,kh.sdt,kh.diaChi,kh.email,
                           hs.maHSBA,pk.maPK
                    """ + tu_ + " ORDER BY hd.ngayLap DESC, hd.maHD DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
                    this::mapDong, tham);
            return new TrangDanhSach(dong, t, soTrang, tongSo, (BigDecimal) tong[1]);
        });
    }

    /**
     * Chuyển một dòng kết quả thành dòng danh sách hóa đơn.
     */
    private DongDanhSach mapDong(ResultSet r) throws SQLException {
        KhachHang kh = KhachHang.tuDuLieu(r.getString("maKH"), r.getString("tenKH"),
                r.getObject("ngaySinh", LocalDate.class), r.getBoolean("gioiTinh"),
                r.getString("sdt"), r.getString("diaChi"), r.getString("email"));
        PhieuKham pk = new PhieuKham();
        pk.setMaPK(r.getString("maPK"));
        pk.setHoSoBenhAn(new HoSoBenhAn(r.getString("maHSBA"), null, kh));
        HoaDon hd = new HoaDon();
        hd.setMaHD(r.getString("maHD"));
        hd.setNgayLap(r.getObject("ngayLap", LocalDateTime.class));
        hd.setTongKhuyenMai(r.getBigDecimal("tongKhuyenMai"));
        hd.setPhieuKham(pk);
        hd.setTrangThai(r.getBoolean("trangThai"));
        hd = HoaDon.tuDuLieuTaiChinh(hd, kh, r.getString("tenKhachHang"), r.getString("sdtKhachHang"),
                r.getString("diaChiKhachHang"), r.getBigDecimal("tongTienHang"), r.getBigDecimal("tongThueGTGT"),
                r.getBigDecimal("tongKhuyenMai"), r.getBigDecimal("tongThanhToan"), r.getBigDecimal("tongDaThu"));
        return new DongDanhSach(hd, kh, r.getBigDecimal("tongThanhToan"));
    }

    private static final String SQL_SELECT = """
            SELECT maHD, ngayLap, trangThai, hinhThucThanhToan, ngayThanhToan, tongKhuyenMai,
                   maPK, maVoucher, maNV_ThuNgan, maKH, tenKhachHang, sdtKhachHang, diaChiKhachHang,
                   tongTienHang, tongThueGTGT, tongThanhToan, tongDaThu
            FROM HoaDon
            """;

    /**
     * Lấy tất cả hóa đơn.
     */
    public List<HoaDon> layTatCa() {
        return timKiem(LocalDate.of(2000, 1, 1), LocalDate.of(2100, 1, 1), null);
    }

    /**
     * Tìm hóa đơn theo khoảng ngày và trạng thái thu.
     */
    public List<HoaDon> timKiem(LocalDate tu, LocalDate den, Boolean daTra) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return JdbcHelper.query(c, SQL_SELECT
                    + " WHERE ngayLap>=? AND ngayLap<? AND (? IS NULL OR trangThai=?)"
                    + " ORDER BY ngayLap DESC",
                    r -> loc(mapRow(c, r), actor.vaiTro()),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), daTra, daTra);
        });
    }

    /**
     * Lấy hóa đơn theo mã.
     */
    public HoaDon layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return loc(layTheoMa(c, ma), actor.vaiTro());
        });
    }

    /**
     * Lấy hóa đơn của phiếu khám.
     */
    public HoaDon layTheoPhieuKham(String maPK) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return loc(JdbcHelper.one(c, SQL_SELECT + " WHERE maPK=?",
                    r -> mapRow(c, r), maPK), actor.vaiTro());
        });
    }

    /**
     * Lấy hóa đơn theo mã trên kết nối có sẵn.
     */
    private HoaDon layTheoMa(Connection c, String ma) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maHD=?",
                r -> mapRow(c, r), ma);
    }

    /**
     * Tạo hóa đơn và chụp các dòng từ phiếu khám đã hoàn tất.
     */
    String taoTuPhieuKham(Connection c, String maPK) throws SQLException {
        yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM PhieuKham WHERE maPK=?"
                + " AND trangThai='HOAN_TAT'", maPK), "Phiếu khám chưa hoàn tất.");
        yeuCau(!JdbcHelper.exists(c, "SELECT 1 FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maPK=?",
                maPK), "Phiếu khám đã có hóa đơn.");

        String ma = MaSinh.maMoi(c, MaSinh.Bang.HOA_DON, LocalDate.now());
        JdbcHelper.update(c, """
                INSERT INTO HoaDon(maHD,maPK,ngayLap,maKH,tenKhachHang,sdtKhachHang,diaChiKhachHang)
                SELECT ?,p.maPK,?,k.maKH,k.tenKH,k.sdt,k.diaChi FROM PhieuKham p
                JOIN HoSoBenhAn h ON h.maHSBA=p.maHSBA JOIN KhachHang k ON k.maKH=h.maKH
                WHERE p.maPK=?
                """, ma, LocalDateTime.now().withNano(0), maPK);
        new ChiTietHoaDonDAO().them(c, ma, maPK);
        return ma;
    }

    /**
     * Tính tổng tiền gồm thuế của phiếu khám trước giảm giá.
     */
    static BigDecimal tongTruocGiam(Connection c, String maPK) throws SQLException {
        return JdbcHelper.one(c, "SELECT COALESCE(SUM(thanhTien"
                + "+ROUND(thanhTien*mucThueGTGT/100,0)),0)"
                + " FROM ChiTietPhieuKham WHERE maPK=?",
                r -> r.getBigDecimal(1), maPK);
    }

    /**
     * Tải dòng hóa đơn và voucher phù hợp cho màn thanh toán.
     */
    public DuLieuThanhToan taiDuLieuThanhToan(String maHD) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return new DuLieuThanhToan(layDongHoaDon(c, maHD), layVoucherGoiY(c, maHD));
        });
    }

    /**
     * Lấy các dòng đã chụp của hóa đơn.
     */
    public List<DongHoaDon> layDongHoaDon(String maHD) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return layDongHoaDon(c, maHD);
        });
    }

    /**
     * Lấy các dòng hóa đơn trên kết nối có sẵn.
     */
    static List<DongHoaDon> layDongHoaDon(Connection c, String maHD) throws SQLException {
        return ChiTietHoaDonDAO.layDong(c, maHD);
    }

    /**
     * Lấy các voucher còn hiệu lực phủ dịch vụ của hóa đơn.
     */
    public static List<VoucherGoiY> layVoucherGoiY(Connection c, String maHD) throws SQLException {
        LocalDate day = LocalDate.now();
        List<CapVoucher> cap = JdbcHelper.query(c, """
                SELECT m.maDV,v.maVoucher,v.tenVoucher,v.loaiGiam,v.giaGiam,v.giaTriGiamToiDa,
                       v.ngayBatDau,v.ngayKetThuc
                FROM VoucherDichVu m JOIN Voucher v ON v.maVoucher=m.maVoucher
                WHERE v.trangThai=1 AND v.ngayBatDau<=? AND v.ngayKetThuc>=?
                  AND EXISTS(SELECT 1 FROM ChiTietHoaDon d WHERE d.maHD=? AND d.maDV=m.maDV)
                ORDER BY v.maVoucher,m.maDV
                """, r -> new CapVoucher(r.getString("maDV"), new Voucher(
                r.getString("maVoucher"), r.getString("tenVoucher"), r.getBoolean("loaiGiam"),
                r.getBigDecimal("giaGiam"), r.getBigDecimal("giaTriGiamToiDa"),
                r.getObject("ngayBatDau", LocalDate.class),
                r.getObject("ngayKetThuc", LocalDate.class), true)), day, day, maHD);
        Map<String, Voucher> theoMa = new LinkedHashMap<>();
        Map<String, List<String>> dvTheoMa = new LinkedHashMap<>();
        for (CapVoucher x : cap) {
            String ma = x.voucher().getMaVoucher();
            theoMa.putIfAbsent(ma, x.voucher());
            dvTheoMa.computeIfAbsent(ma, k -> new ArrayList<>()).add(x.maDV());
        }
        List<VoucherGoiY> kq = new ArrayList<>();
        for (Map.Entry<String, Voucher> e : theoMa.entrySet()) {
            kq.add(new VoucherGoiY(e.getValue(), List.copyOf(dvTheoMa.get(e.getKey()))));
        }
        return kq;
    }

    /**
     * Xem trước thanh toán bằng đúng hàm tính lúc ghi DB.
     */
    public static XemTruocThanhToan tinhXemTruoc(DuLieuThanhToan duLieu, Voucher chon,
            CachChonVoucher cach) {
        if (cach == CachChonVoucher.GIU_NGUYEN) {
            return tomTatDaLuu(duLieu.dong());
        }
        Map<String, Voucher> theoDichVu = KhuyenMaiHoaDon.chonVoucher(duLieu.dong(),
                duLieu.voucher(), cach, chon == null ? null : chon.getMaVoucher());
        return KhuyenMaiHoaDon.tinh(duLieu.dong(), theoDichVu);
    }

    /**
     * Tổng hợp các số đã lưu trên dòng hóa đơn.
     */
    public static XemTruocThanhToan tomTatDaLuu(List<DongHoaDon> rows) {
        List<DongXemTruoc> dong = new ArrayList<>();
        BigDecimal hang = BigDecimal.ZERO;
        BigDecimal thue = BigDecimal.ZERO;
        BigDecimal giam = BigDecimal.ZERO;
        BigDecimal[] theoMuc = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        BigDecimal[] thueTheoMuc = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        Set<String> daAp = new LinkedHashSet<>();
        for (DongHoaDon r : rows) {
            BigDecimal muc = r.thueSuatGTGT() == null ? BigDecimal.ZERO : r.thueSuatGTGT();
            int nhom = KhuyenMaiHoaDon.nhomThue(muc);
            hang = hang.add(r.tienHang());
            giam = giam.add(r.tienGiam());
            thue = thue.add(r.tienGTGT());
            theoMuc[nhom] = theoMuc[nhom].add(r.tienHang().subtract(r.tienGiam()));
            thueTheoMuc[nhom] = thueTheoMuc[nhom].add(r.tienGTGT());
            if (r.maVoucher() != null) {
                daAp.add(r.maVoucher());
            }
            dong.add(new DongXemTruoc(r.maCTHD(), r.maDV(), r.tenDichVu(), r.donViTinh(),
                    r.soLuong(), r.donGia(), r.thueSuatGTGT(), r.tienHang(), r.tienGiam(),
                    r.tienGTGT(), r.thanhTien(), r.maVoucher()));
        }
        return new XemTruocThanhToan(List.copyOf(dong), hang, thue, giam,
                hang.subtract(giam).add(thue), theoMuc[0], thueTheoMuc[1], thueTheoMuc[2],
                List.copyOf(daAp));
    }

    /**
     * Tính tiền thối; số âm là khách đưa thiếu.
     */
    public static BigDecimal tinhTienThoi(BigDecimal khachDua, BigDecimal tong) {
        return khachDua.subtract(tong);
    }

    /**
     * Cộng các dòng rồi chốt tổng vào hóa đơn.
     */
    public static void chotChiTiet(HoaDon hoaDon, List<ChiTietHoaDon> ds) {
        if (ds == null || ds.isEmpty()) {
            throw new IllegalArgumentException("Hóa đơn phải có dịch vụ.");
        }
        BigDecimal hang = BigDecimal.ZERO;
        BigDecimal thue = BigDecimal.ZERO;
        BigDecimal giam = BigDecimal.ZERO;
        BigDecimal tong = BigDecimal.ZERO;
        for (ChiTietHoaDon dong : ds) {
            tong = tong.add(ChiTietHoaDonDAO.tinhThanhTien(dong));
            hang = hang.add(ChiTietHoaDonDAO.tinhTienHang(dong));
            thue = thue.add(ChiTietHoaDonDAO.tinhTienGTGT(dong));
            giam = giam.add(dong.getTienGiam());
        }
        hoaDon.chotChiTiet(ds, hang, thue, giam, tong);
    }

    /**
     * Tính doanh thu đã thu theo từng ngày, ngày không phát sinh là 0.
     */
    public Map<LocalDate, BigDecimal> doanhThuTheoNgay(LocalDate den, int soNgay) {
        LocalDate tu = den.minusDays(soNgay - 1L);
        Map<LocalDate, BigDecimal> kq = new LinkedHashMap<>();
        for (LocalDate d = tu; !d.isAfter(den); d = d.plusDays(1)) {
            kq.put(d, BigDecimal.ZERO);
        }
        JdbcHelper.doc(c -> JdbcHelper.query(c, """
                SELECT CAST(ngayThanhToan AS DATE),SUM(tongThanhToan) FROM HoaDon
                WHERE trangThai=1 AND ngayThanhToan>=? AND ngayThanhToan<?
                GROUP BY CAST(ngayThanhToan AS DATE)
                """, r -> kq.put(r.getObject(1, LocalDate.class), r.getBigDecimal(2)),
                tu.atStartOfDay(), den.plusDays(1).atStartOfDay()));
        return kq;
    }

    /**
     * Cộng tổng thanh toán của danh sách hóa đơn, bỏ giá trị trống.
     */
    public static BigDecimal tinhTongDanhSach(java.util.stream.Stream<BigDecimal> cacTong) {
        return cacTong.filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Tính số tiền còn nợ của hóa đơn.
     */
    public static BigDecimal tinhConNo(HoaDon hoaDon) {
        return hoaDon.getTongThanhToan().subtract(hoaDon.getTongDaThu()).max(BigDecimal.ZERO);
    }

    /**
     * Lấy tổng thanh toán của hóa đơn.
     */
    public BigDecimal tinhTongTien(String maHD) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            BigDecimal tong = JdbcHelper.one(c, "SELECT tongThanhToan FROM HoaDon WHERE maHD=?", r -> r.getBigDecimal(1), maHD);
            yeuCau(tong != null, "Hóa đơn không tồn tại.");
            return tong;
        });
    }

    /**
     * Áp voucher cho hóa đơn; không truyền mã thì tự chọn mã tốt nhất.
     */
    public boolean apDungVoucher(String maHD, String maVoucher) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            MaSinh.khoa(c, "BClinic:thu:" + maHD);
            String ma = maVoucher == null || maVoucher.isBlank() ? null : maVoucher.trim();
            apDungKhuyenMai(c, maHD,
                    ma == null ? CachChonVoucher.TU_DONG : CachChonVoucher.MA_CU_THE, ma);
            NhatKy.ghi(c, "AP_DUNG_VOUCHER", maHD);
            return true;
        });
    }

    /**
     * Thanh toán hết hóa đơn, tự chọn voucher.
     */
    public BigDecimal thanhToan(String maHD, String hinhThuc, BigDecimal soTienNhan) {
        return thanhToan(maHD, hinhThuc, soTienNhan, null, CachChonVoucher.TU_DONG);
    }

    /**
     * Thanh toán hết hóa đơn với mã voucher chỉ định.
     */
    public BigDecimal thanhToan(String maHD, String hinhThuc, BigDecimal soTienNhan, String maVoucherMoi) {
        String ma = maVoucherMoi == null || maVoucherMoi.isBlank() ? null : maVoucherMoi.trim();
        return thanhToan(maHD, hinhThuc, soTienNhan, ma,
                ma == null ? CachChonVoucher.TU_DONG : CachChonVoucher.MA_CU_THE);
    }

    /**
     * Thanh toán hết hóa đơn theo cách chọn voucher.
     */
    public BigDecimal thanhToan(String maHD, String hinhThuc, BigDecimal soTienNhan, String maVoucherMoi,
            CachChonVoucher cach) {
        return new PhieuThuDAO().thanhToanHet(maHD, hinhThuc, soTienNhan, cach,
                maVoucherMoi == null || maVoucherMoi.isBlank() ? null : maVoucherMoi.trim());
    }

    /**
     * Ẩn thông tin lâm sàng của phiếu khám theo vai trò.
     */
    private HoaDon loc(HoaDon hd, VaiTro vaiTro) {
        if (hd != null) {
            PhieuKhamDAO.loc(hd.getPhieuKham(), vaiTro);
        }
        return hd;
    }

    /**
     * Chuyển một dòng kết quả thành hóa đơn.
     */
    private HoaDon mapRow(Connection c, ResultSet r) throws SQLException {
        String maVoucher = r.getString("maVoucher");
        String maNV = r.getString("maNV_ThuNgan");
        HoaDon hd = new HoaDon(
                r.getString("maHD"),
                r.getObject("ngayLap", LocalDateTime.class),
                r.getBoolean("trangThai"),
                r.getString("hinhThucThanhToan"),
                r.getObject("ngayThanhToan", LocalDateTime.class),
                r.getBigDecimal("tongKhuyenMai"),
                new PhieuKhamDAO().layTheoMa(c, r.getString("maPK"), true),
                maVoucher == null ? null : new VoucherDAO().layTheoMa(c, maVoucher),
                maNV == null ? null : new NhanVienDAO().layTheoMa(c, maNV));
        return HoaDon.tuDuLieuTaiChinh(hd, hd.getPhieuKham().getHoSoBenhAn().getKhachHang(),
                r.getString("tenKhachHang"), r.getString("sdtKhachHang"), r.getString("diaChiKhachHang"),
                r.getBigDecimal("tongTienHang"), r.getBigDecimal("tongThueGTGT"), r.getBigDecimal("tongKhuyenMai"),
                r.getBigDecimal("tongThanhToan"), r.getBigDecimal("tongDaThu"));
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

    /**
     * Áp khuyến mãi lên hóa đơn chưa thu; sau lần thu đầu thì đã chốt.
     */
    static void apDungKhuyenMai(Connection c, String maHD, CachChonVoucher cach, String maNhap)
            throws SQLException {
        BigDecimal daThu = JdbcHelper.one(c,
                "SELECT tongDaThu FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHD=?",
                r -> r.getBigDecimal(1), maHD);
        if (daThu == null) {
            throw new BusinessException("Hóa đơn không tồn tại.");
        }
        if (daThu.signum() > 0) {
            // Đã thu lần đầu thì khuyến mãi đã chốt: tự động/giữ nguyên không đổi, còn cố đổi thì báo lỗi.
            if (cach == CachChonVoucher.TU_DONG
                    || cach == CachChonVoucher.GIU_NGUYEN) {
                return;
            }
            throw new BusinessException("Khuyến mãi đã chốt sau lần thu đầu tiên.");
        }
        if (cach == CachChonVoucher.GIU_NGUYEN) {
            return;
        }

        List<DongHoaDon> rows = ChiTietHoaDonDAO.layDong(c, maHD);
        List<VoucherGoiY> goiY = layVoucherGoiY(c, maHD);
        Map<String, Voucher> chon = KhuyenMaiHoaDon.chonVoucher(rows, goiY, cach, maNhap);
        XemTruocThanhToan kq = KhuyenMaiHoaDon.tinh(rows, chon);

        for (DongXemTruoc d : kq.dong()) {
            ChiTietHoaDonDAO.capNhatKhuyenMai(c, chon.get(d.maDV()), d);
        }
        // Chỉ giữ cột cũ khi hóa đơn có đúng một mã; nguồn hiển thị vẫn là ChiTietHoaDon.
        List<String> codes = kq.maVoucherDaAp();
        JdbcHelper.update(c, "UPDATE HoaDon SET maVoucher=? WHERE maHD=?",
                codes.size() == 1 ? codes.get(0) : null, maHD);
    }
}
