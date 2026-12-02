package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.quanlynhakhoa.dao.support.DocThongKe;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * UC035: dữ liệu tổng quan Quản lý, tách riêng khỏi báo cáo doanh thu.
 */
public class TongQuanQuanLyDAO {

    private static final ZoneId MUI_GIO_PHONG_KHAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final Clock dongHo;

    /**
     * Tạo DAO dùng đồng hồ hệ thống giờ Việt Nam.
     */
    public TongQuanQuanLyDAO() {
        this(Clock.system(MUI_GIO_PHONG_KHAM));
    }

    /**
     * Tạo DAO với đồng hồ chỉ định.
     */
    public TongQuanQuanLyDAO(Clock dongHo) {
        this.dongHo = Objects.requireNonNull(dongHo).withZone(MUI_GIO_PHONG_KHAM);
    }

    /**
     * Lấy thời điểm hiện tại theo đồng hồ của DAO.
     */
    LocalDateTime thoiDiemHienTai() {
        return LocalDateTime.now(dongHo);
    }

    /**
     * Số liệu tổng quan ngắn trong ngày.
     */
    public record TongQuan(long lichHen, BigDecimal daThu, BigDecimal choThanhToan,
            long nhaSiDangKham) {

    }

    /**
     * Lấy tổng quan ngắn của một ngày.
     */
    public TongQuan tongQuanTrongNgay(LocalDate ngay) {
        TongQuanQuanLy data = layTongQuanQuanLy(ngay);
        return new TongQuan(data.tongLichHen(), data.daThu(), data.conPhaiThu(),
                ngay.equals(data.capNhatLuc().toLocalDate())
                ? data.nhaSi().stream().filter(ns -> ns.benhNhanDangKham() != null).count() : 0);
    }

    /**
     * Doanh thu của một ngày.
     */
    public record DoanhThuNgay(LocalDate ngay, BigDecimal soTien) {

    }

    /**
     * Một lịch hẹn trong ngày.
     */
    public record LichHenTrongNgay(String maLH, LocalDateTime ngayGio, String benhNhan,
            String nhaSi, TrangThaiLichHen trangThai,
            String trangThaiPhieu) {

    }

    /**
     * Tình trạng hiện tại của một nha sĩ.
     */
    public record NhaSiHienTai(String maNV, String hoTen, boolean trongCa, boolean nghiPhep,
            String benhNhanDangKham, LocalDateTime batDauKham,
            String benhNhanTiep, LocalDateTime lichTiep) {

    }

    /**
     * Ca trực đang diễn ra.
     */
    public record CaHienTai(String caTruc, LocalTime batDau, LocalTime ketThuc) {

    }

    /**
     * Dữ liệu tổng quan Quản lý trong một ngày.
     */
    public record TongQuanQuanLy(LocalDate ngayXem, LocalDateTime capNhatLuc, long tongLichHen, long daDat,
            long daDen, long hoanTat, long daHuy,
            long hoaDonDaTra, BigDecimal daThu, long hoaDonChuaTra,
            BigDecimal conPhaiThu, BigDecimal thuBayNgay,
            BigDecimal thuBayNgayTruoc, List<DoanhThuNgay> bieuDo,
            List<LichHenTrongNgay> lichHen, List<NhaSiHienTai> nhaSi,
            CaHienTai caHienTai) {

        public TongQuanQuanLy {
            bieuDo = List.copyOf(bieuDo);
            lichHen = List.copyOf(lichHen);
            nhaSi = List.copyOf(nhaSi);
        }

        /**
         * Tính doanh thu dự kiến gồm đã thu và còn phải thu.
         */
        public BigDecimal doanhThuDuKien() {
            return daThu.add(conPhaiThu);
        }

        /**
         * Tính tăng trưởng doanh thu bảy ngày so với kỳ trước.
         */
        public Optional<BigDecimal> tangTruong() {
            return tinhTyLeTangTruong(thuBayNgay, thuBayNgayTruoc);
        }
    }

    /**
     * Tính phần trăm tăng trưởng, rỗng nếu không so sánh được.
     */
    static Optional<BigDecimal> tinhTyLeTangTruong(BigDecimal moi, BigDecimal cu) {
        if (cu.signum() == 0) {
            return moi.signum() == 0 ? Optional.of(BigDecimal.ZERO) : Optional.empty();
        }
        return Optional.of(moi.subtract(cu).multiply(BigDecimal.valueOf(100))
                .divide(cu, 1, RoundingMode.HALF_UP));
    }

    /**
     * Bổ sung các ngày không phát sinh doanh thu bằng 0.
     */
    static List<DoanhThuNgay> boSungNgayKhongPhatSinh(LocalDate ngay, List<DoanhThuNgay> rows) {
        Map<LocalDate, BigDecimal> byDate = new HashMap<>();
        for (DoanhThuNgay row : rows) {
            byDate.merge(row.ngay(), row.soTien(), BigDecimal::add);
        }
        List<DoanhThuNgay> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = ngay.minusDays(i);
            result.add(new DoanhThuNgay(d, byDate.getOrDefault(d, BigDecimal.ZERO)));
        }
        return List.copyOf(result);
    }

    /**
     * Lấy tổng quan Quản lý hôm nay, không đổi trạng thái lịch.
     */
    public TongQuanQuanLy layTongQuanQuanLy() {
        return layTongQuanQuanLy(thoiDiemHienTai().toLocalDate());
    }

    /**
     * Lấy tổng quan Quản lý của một ngày, chỉ Quản lý.
     */
    public TongQuanQuanLy layTongQuanQuanLy(LocalDate ngay) {
        yeuCau(ngay != null && ngay.getYear() >= 1900 && ngay.getYear() <= 9998,
                "Ngày xem phải trong khoảng năm 1900 đến 9998.");
        return DocThongKe.quanLy(c -> {
            LocalDateTime now = thoiDiemHienTai();
            boolean homNay = ngay.equals(now.toLocalDate());
            Actor actor = PhanQuyen.quyen(c, VaiTro.QUANLY);

            List<LichHenTrongNgay> appointments = JdbcHelper.query(c, """
                    SELECT lh.maLH,lh.ngayGioHen,kh.tenKH,nv.hoTenNV,lh.trangThai,pk.trangThai
                    FROM LichHen lh JOIN KhachHang kh ON kh.maKH=lh.maKH
                    JOIN NhanVien nv ON nv.maNV=lh.maNV LEFT JOIN PhieuKham pk ON pk.maLH=lh.maLH
                    WHERE lh.ngayGioHen>=? AND lh.ngayGioHen<? ORDER BY lh.ngayGioHen,lh.maLH
                    """, r -> new LichHenTrongNgay(r.getString(1),
                    r.getObject(2, LocalDateTime.class), r.getString(3), r.getString(4),
                    TrangThaiLichHen.valueOf(r.getString(5)), r.getString(6)),
                    ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay());

            /**
             * Số hóa đơn đã trả, chưa trả và tiền tương ứng.
             */
            record HoaDonTong(long daTra, BigDecimal daThu, long chuaTra, BigDecimal conLai) {

            }
            HoaDonTong invoices = JdbcHelper.one(c, """
                    SELECT COALESCE(SUM(CASE WHEN hd.trangThai=1 THEN CAST(1 AS BIGINT) ELSE 0 END),0),
                           COALESCE(SUM(CASE WHEN hd.trangThai=1 THEN hd.tongThanhToan ELSE 0 END),0),
                           COALESCE(SUM(CASE WHEN hd.trangThai=0 THEN CAST(1 AS BIGINT) ELSE 0 END),0),
                           COALESCE(SUM(CASE WHEN hd.trangThai=0 THEN hd.tongThanhToan ELSE 0 END),0)
                    FROM HoaDon hd
                    WHERE hd.ngayLap>=? AND hd.ngayLap<?
                    """, r -> new HoaDonTong(r.getLong(1), r.getBigDecimal(2),
                    r.getLong(3), r.getBigDecimal(4)),
                    ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay());

            List<DoanhThuNgay> fourteen = JdbcHelper.query(c, """
                    SELECT CAST(hd.ngayThanhToan AS DATE),SUM(hd.tongThanhToan)
                    FROM HoaDon hd
                    WHERE hd.trangThai=1 AND hd.ngayThanhToan>=? AND hd.ngayThanhToan<?
                    GROUP BY CAST(hd.ngayThanhToan AS DATE) ORDER BY CAST(hd.ngayThanhToan AS DATE)
                    """, r -> new DoanhThuNgay(r.getObject(1, LocalDate.class), r.getBigDecimal(2)),
                    ngay.minusDays(13).atStartOfDay(), ngay.plusDays(1).atStartOfDay());

            List<DoanhThuNgay> chart = boSungNgayKhongPhatSinh(ngay, fourteen);
            BigDecimal total = chart.stream().map(DoanhThuNgay::soTien)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal previous = fourteen.stream().filter(d -> d.ngay().isBefore(ngay.minusDays(6)))
                    .map(DoanhThuNgay::soTien).reduce(BigDecimal.ZERO, BigDecimal::add);

            List<NhaSiHienTai> doctors = homNay ? JdbcHelper.query(c, """
                    SELECT nv.maNV,nv.hoTenNV,
                        CASE WHEN EXISTS(SELECT 1 FROM LichLamViec ll WHERE ll.maNV=nv.maNV AND ll.ngayTruc=?
                            AND ll.gioBatDau<=? AND ll.gioKetThuc>? AND ll.trangThai='DA_PHAN_CONG') THEN 1 ELSE 0 END,
                        CASE WHEN EXISTS(SELECT 1 FROM LichLamViec ll WHERE ll.maNV=nv.maNV AND ll.ngayTruc=?
                            AND ll.gioBatDau<=? AND ll.gioKetThuc>? AND ll.trangThai='NGHI_PHEP') THEN 1 ELSE 0 END,
                        active.tenKH,active.ngayLap,nextVisit.tenKH,nextVisit.ngayGioHen
                    FROM NhanVien nv JOIN TaiKhoan tk ON tk.maNV=nv.maNV
                    OUTER APPLY(SELECT TOP 1 kh.tenKH,pk.ngayLap FROM PhieuKham pk
                        JOIN LichHen lh ON lh.maLH=pk.maLH JOIN KhachHang kh ON kh.maKH=lh.maKH
                        WHERE lh.maNV=nv.maNV AND pk.trangThai='DANG_KHAM' AND pk.ngayLap<=?
                        ORDER BY pk.ngayLap,pk.maPK) active
                    OUTER APPLY(SELECT TOP 1 kh.tenKH,lh.ngayGioHen FROM LichHen lh JOIN KhachHang kh ON kh.maKH=lh.maKH
                        WHERE lh.maNV=nv.maNV AND lh.trangThai='DA_DAT' AND lh.ngayGioHen>=? AND lh.ngayGioHen<?
                        ORDER BY lh.ngayGioHen,lh.maLH) nextVisit
                    WHERE tk.vaiTro='NHASI' AND tk.trangThai=1 ORDER BY nv.hoTenNV,nv.maNV
                    """, r -> new NhaSiHienTai(r.getString(1), r.getString(2),
                    r.getBoolean(3), r.getBoolean(4), r.getString(5),
                    r.getObject(6, LocalDateTime.class), r.getString(7),
                    r.getObject(8, LocalDateTime.class)),
                    ngay, now.toLocalTime(), now.toLocalTime(),
                    ngay, now.toLocalTime(), now.toLocalTime(),
                    now, now, ngay.plusDays(1).atStartOfDay()) : JdbcHelper.query(c, """
                    SELECT nv.maNV,nv.hoTenNV,
                        CASE WHEN EXISTS(SELECT 1 FROM LichLamViec ll WHERE ll.maNV=nv.maNV
                            AND ll.ngayTruc=? AND ll.trangThai='DA_PHAN_CONG') THEN 1 ELSE 0 END,
                        CASE WHEN EXISTS(SELECT 1 FROM LichLamViec ll WHERE ll.maNV=nv.maNV
                            AND ll.ngayTruc=? AND ll.trangThai='NGHI_PHEP') THEN 1 ELSE 0 END
                    FROM NhanVien nv JOIN TaiKhoan tk ON tk.maNV=nv.maNV
                    WHERE tk.vaiTro='NHASI' AND tk.trangThai=1 ORDER BY nv.hoTenNV,nv.maNV
                    """, r -> new NhaSiHienTai(r.getString(1), r.getString(2),
                    r.getBoolean(3), r.getBoolean(4), null, null, null, null), ngay, ngay);

            CaHienTai shift = JdbcHelper.one(c, """
                    SELECT TOP 1 caTruc,gioBatDau,gioKetThuc FROM LichLamViec WHERE maNV=? AND ngayTruc=?
                    AND gioBatDau<=? AND gioKetThuc>? AND trangThai='DA_PHAN_CONG' ORDER BY gioBatDau
                    """, r -> new CaHienTai(r.getString(1),
                    r.getObject(2, LocalTime.class), r.getObject(3, LocalTime.class)),
                    actor.maNV(), now.toLocalDate(), now.toLocalTime(), now.toLocalTime());

            long[] counts = new long[TrangThaiLichHen.values().length];
            for (LichHenTrongNgay appointment : appointments) {
                counts[appointment.trangThai().ordinal()]++;
            }
            return new TongQuanQuanLy(ngay, now, appointments.size(),
                    counts[TrangThaiLichHen.DA_DAT.ordinal()],
                    counts[TrangThaiLichHen.DA_DEN.ordinal()],
                    counts[TrangThaiLichHen.HOAN_TAT.ordinal()],
                    counts[TrangThaiLichHen.DA_HUY.ordinal()],
                    invoices.daTra(), invoices.daThu(), invoices.chuaTra(), invoices.conLai(),
                    total, previous, chart, appointments, doctors, shift);
        });
    }

    /**
     * Báo lỗi nghiệp vụ khi điều kiện sai.
     */
    private static void yeuCau(boolean dieuKien, String message) {
        if (!dieuKien) {
            throw new BusinessException(message);
        }
    }
}
