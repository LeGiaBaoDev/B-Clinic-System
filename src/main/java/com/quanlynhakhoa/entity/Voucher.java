package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Voucher giảm giá theo phần trăm hoặc số tiền.
 */
public class Voucher {

    private String maVoucher;
    private String tenVoucher;
    private boolean loaiGiam;
    private BigDecimal giaGiam = BigDecimal.ZERO;
    private BigDecimal giaTriGiamToiDa = BigDecimal.ZERO;
    private LocalDate ngayBatDau;
    private LocalDate ngayKetThuc;
    private boolean trangThai = true;

    /**
     * Tạo đối tượng rỗng.
     */
    public Voucher() {
    }

    /**
     * Tạo bản sao từ đối tượng khác.
     */
    public Voucher(Voucher other) {
        this.maVoucher = other.maVoucher;
        this.tenVoucher = other.tenVoucher;
        this.loaiGiam = other.loaiGiam;
        this.giaGiam = other.giaGiam;
        this.giaTriGiamToiDa = other.giaTriGiamToiDa;
        this.ngayBatDau = other.ngayBatDau;
        this.ngayKetThuc = other.ngayKetThuc;
        this.trangThai = other.trangThai;
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public Voucher(String maVoucher, String tenVoucher, boolean loaiGiam, BigDecimal giaGiam, BigDecimal giaTriGiamToiDa, LocalDate ngayBatDau, LocalDate ngayKetThuc, boolean trangThai) {
        setMaVoucher(maVoucher);
        setTenVoucher(tenVoucher);
        setLoaiGiam(loaiGiam);
        setGiaGiam(giaGiam);
        setGiaTriGiamToiDa(giaTriGiamToiDa);
        setNgayBatDau(ngayBatDau);
        setNgayKetThuc(ngayKetThuc);
        setTrangThai(trangThai);
    }

    public String getMaVoucher() {
        return maVoucher;
    }

    public void setMaVoucher(String maVoucher) {
        if (maVoucher != null && !maVoucher.matches("VC\\d{3}")) {
            throw new IllegalArgumentException("Mã voucher không đúng định dạng");
        }
        this.maVoucher = maVoucher;
    }

    public String getTenVoucher() {
        return tenVoucher;
    }

    public void setTenVoucher(String tenVoucher) {
        if (tenVoucher == null || tenVoucher.isBlank() || tenVoucher.trim().length() < 2 || tenVoucher.trim().length() > 100) {
            throw new IllegalArgumentException("Tên voucher không được rỗng");
        }
        this.tenVoucher = tenVoucher.trim();
    }

    public boolean isLoaiGiam() {
        return loaiGiam;
    }

    public void setLoaiGiam(boolean loaiGiam) {
        if (loaiGiam && giaGiam.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Giá trị giảm phần trăm không được vượt quá 100");
        }
        this.loaiGiam = loaiGiam;
    }

    public BigDecimal getGiaGiam() {
        return giaGiam;
    }

    public void setGiaGiam(BigDecimal value) {
        if (value == null || value.signum() <= 0 || loaiGiam && value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Giá trị giảm không hợp lệ");
        }
        giaGiam = ChiTietHoaDon.tien(value);
    }

    /**
     * 0 nghĩa là không giới hạn; null được coi là 0.
     */
    public BigDecimal getGiaTriGiamToiDa() {
        return giaTriGiamToiDa;
    }

    public void setGiaTriGiamToiDa(BigDecimal value) {
        if (value != null && value.signum() < 0) {
            throw new IllegalArgumentException("Giá trị giảm tối đa không được âm");
        }
        giaTriGiamToiDa = ChiTietHoaDon.tien(value == null ? BigDecimal.ZERO : value);
    }

    public LocalDate getNgayBatDau() {
        return ngayBatDau;
    }

    public void setNgayBatDau(LocalDate ngayBatDau) {
        if (ngayBatDau == null || (ngayKetThuc != null && !ngayBatDau.isBefore(ngayKetThuc))) {
            throw new IllegalArgumentException("Ngày bắt đầu không hợp lệ");
        }
        this.ngayBatDau = ngayBatDau;
    }

    public LocalDate getNgayKetThuc() {
        return ngayKetThuc;
    }

    public void setNgayKetThuc(LocalDate ngayKetThuc) {
        if (ngayKetThuc == null || (ngayBatDau != null && !ngayKetThuc.isAfter(ngayBatDau))) {
            throw new IllegalArgumentException("Thời hạn không hợp lệ");
        }
        this.ngayKetThuc = ngayKetThuc;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    /**
     * Kiểm tra voucher còn hiệu lực vào ngày chỉ định.
     */
    public boolean kiemTraHieuLuc(LocalDate ngay) {
        return trangThai && !ngay.isBefore(ngayBatDau) && !ngay.isAfter(ngayKetThuc);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Voucher other)) {
            return false;
        }
        return maVoucher != null && maVoucher.equals(other.maVoucher);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maVoucher);
    }

    @Override
    public String toString() {
        return "Voucher[maVoucher=" + maVoucher + ", tenVoucher=" + tenVoucher + ", giaGiam=" + giaGiam + ", ngayKetThuc=" + ngayKetThuc + "]";
    }
}
