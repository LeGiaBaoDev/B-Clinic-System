package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.quanlynhakhoa.entity.enums.TrangThaiDotDieuTri;

/**
 * Đợt điều trị nhiều buổi của một khách hàng.
 */
public class DotDieuTri {

    private String maDot;
    private String maKH;
    private String maNV;
    private String tenDot;
    private LocalDate ngayBatDau;
    private LocalDate ngayKetThucDuKien;
    private BigDecimal tongChiPhi = BigDecimal.ZERO;
    private TrangThaiDotDieuTri trangThai = TrangThaiDotDieuTri.DANG_DIEU_TRI;
    private LocalDateTime ngayTao = LocalDateTime.now();
    private List<DotDieuTriBuoi> buoi = new ArrayList<>();

    /**
     * Tạo đối tượng rỗng.
     */
    public DotDieuTri() {
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public DotDieuTri(String maDot, String maKH, String maNV, String tenDot, LocalDate ngayBatDau, LocalDate ngayKetThucDuKien,
            BigDecimal tongChiPhi, TrangThaiDotDieuTri trangThai, LocalDateTime ngayTao, List<DotDieuTriBuoi> buoi) {
        setMaDot(maDot);
        this.maKH = maKH;
        this.maNV = maNV;
        setTenDot(tenDot);
        setNgayBatDau(ngayBatDau);
        setNgayKetThucDuKien(ngayKetThucDuKien);
        setTongChiPhi(tongChiPhi);
        setTrangThai(trangThai);
        if (ngayTao != null) {
            this.ngayTao = ngayTao;
        }
        setBuoi(buoi);
    }

    public String getMaDot() {
        return maDot;
    }

    public void setMaDot(String value) {
        if (value != null && !value.matches("DDT\\d{9}")) {
            throw new IllegalArgumentException("Mã đợt điều trị không hợp lệ.");
        }
        maDot = value;
    }

    public String getMaKH() {
        return maKH;
    }

    public void setMaKH(String value) {
        maKH = value;
    }

    public String getMaNV() {
        return maNV;
    }

    public void setMaNV(String value) {
        maNV = value;
    }

    public String getTenDot() {
        return tenDot;
    }

    public void setTenDot(String value) {
        if (value == null || value.isBlank() || value.length() > 150) {
            throw new IllegalArgumentException("Tên đợt điều trị không hợp lệ.");
        }
        tenDot = value;
    }

    public LocalDate getNgayBatDau() {
        return ngayBatDau;
    }

    public void setNgayBatDau(LocalDate value) {
        ngayBatDau = Objects.requireNonNull(value, "Thiếu ngày bắt đầu.");
    }

    public LocalDate getNgayKetThucDuKien() {
        return ngayKetThucDuKien;
    }

    public void setNgayKetThucDuKien(LocalDate value) {
        if (value != null && ngayBatDau != null && value.isBefore(ngayBatDau)) {
            throw new IllegalArgumentException("Ngày kết thúc dự kiến phải sau ngày bắt đầu.");
        }
        ngayKetThucDuKien = value;
    }

    public BigDecimal getTongChiPhi() {
        return tongChiPhi;
    }

    public void setTongChiPhi(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Tổng chi phí không được âm.");
        }
        tongChiPhi = value;
    }

    public TrangThaiDotDieuTri getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiDotDieuTri value) {
        trangThai = Objects.requireNonNull(value, "Thiếu trạng thái.");
    }

    public LocalDateTime getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(LocalDateTime value) {
        ngayTao = Objects.requireNonNull(value, "Thiếu ngày tạo.");
    }

    public List<DotDieuTriBuoi> getBuoi() {
        return buoi;
    }

    public void setBuoi(List<DotDieuTriBuoi> value) {
        buoi = value == null ? new ArrayList<>() : new ArrayList<>(value);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof DotDieuTri d && maDot != null && maDot.equals(d.maDot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDot);
    }

    @Override
    public String toString() {
        return "DotDieuTri[maDot=" + maDot + ", tenDot=" + tenDot + "]";
    }
}
