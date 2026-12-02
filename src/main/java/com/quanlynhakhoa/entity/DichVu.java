package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Dịch vụ nha khoa của phòng khám.
 */
public class DichVu {

    /**
     * Khớp cột DichVu.tenDV NVARCHAR(150).
     */
    public static final int TEN_TOI_DA = 150;

    private String maDV;
    private String tenDV;
    private BigDecimal donGia = BigDecimal.ZERO;
    private int thoiLuong;
    private String loTrinhDichVu;
    private boolean trangThai = true;
    private LoaiDichVu loaiDichVu;
    /**
     * Làm theo từng răng (trám, nhổ...): màn khám cho chọn răng số.
     */
    private boolean theoRang;

    /**
     * Điều trị nhiều buổi: lộ trình được lập ở màn Khám.
     */
    private boolean nhieuBuoi;

    public boolean isNhieuBuoi() {
        return nhieuBuoi;
    }

    public void setNhieuBuoi(boolean nhieuBuoi) {
        this.nhieuBuoi = nhieuBuoi;
    }

    public boolean isTheoRang() {
        return theoRang;
    }

    public void setTheoRang(boolean theoRang) {
        this.theoRang = theoRang;
    }

    /**
     * Tạo đối tượng rỗng.
     */
    public DichVu() {
    }

    /**
     * Tạo bản sao từ đối tượng khác.
     */
    public DichVu(DichVu other) {
        this.maDV = other.maDV;
        this.tenDV = other.tenDV;
        this.donGia = other.donGia;
        this.thoiLuong = other.thoiLuong;
        this.loTrinhDichVu = other.loTrinhDichVu;
        this.trangThai = other.trangThai;
        this.loaiDichVu = other.loaiDichVu;
        this.theoRang = other.theoRang;
        this.nhieuBuoi = other.nhieuBuoi;
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public DichVu(String maDV, String tenDV, BigDecimal donGia, int thoiLuong, String loTrinhDichVu, boolean trangThai, LoaiDichVu loaiDichVu) {
        setMaDV(maDV);
        setTenDV(tenDV);
        setDonGia(donGia);
        setThoiLuong(thoiLuong);
        setLoTrinhDichVu(loTrinhDichVu);
        setTrangThai(trangThai);
        setLoaiDichVu(loaiDichVu);
    }

    public String getMaDV() {
        return maDV;
    }

    public void setMaDV(String maDV) {
        if (maDV != null && !maDV.matches("DV\\d{3}")) {
            throw new IllegalArgumentException("Mã dịch vụ không đúng định dạng");
        }
        this.maDV = maDV;
    }

    public String getTenDV() {
        return tenDV;
    }

    public void setTenDV(String tenDV) {
        if (tenDV == null || tenDV.isBlank()) {
            throw new IllegalArgumentException("Tên dịch vụ không được rỗng");
        }
        if (tenDV.trim().length() > TEN_TOI_DA) {
            throw new IllegalArgumentException("Tên dịch vụ tối đa " + TEN_TOI_DA + " ký tự");
        }
        this.tenDV = tenDV.trim();
    }

    public BigDecimal getDonGia() {
        return donGia;
    }

    public void setDonGia(BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException("Đơn giá phải lớn hơn 0");
        }
        donGia = ChiTietHoaDon.tien(value);
    }

    public int getThoiLuong() {
        return thoiLuong;
    }

    public void setThoiLuong(int thoiLuong) {
        if (thoiLuong <= 0) {
            throw new IllegalArgumentException("Thời lượng phải lớn hơn 0 phút");
        }
        this.thoiLuong = thoiLuong;
    }

    public String getLoTrinhDichVu() {
        return loTrinhDichVu;
    }

    public void setLoTrinhDichVu(String loTrinhDichVu) {
        this.loTrinhDichVu = (loTrinhDichVu == null || loTrinhDichVu.isBlank()) ? null : loTrinhDichVu.trim();
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    public LoaiDichVu getLoaiDichVu() {
        return loaiDichVu;
    }

    public void setLoaiDichVu(LoaiDichVu loaiDichVu) {
        if (loaiDichVu == null) {
            throw new IllegalArgumentException("Phải chọn loại dịch vụ");
        }
        this.loaiDichVu = loaiDichVu;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DichVu other)) {
            return false;
        }
        return maDV != null && maDV.equals(other.maDV);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDV);
    }

    @Override
    public String toString() {
        return "DichVu[maDV=" + maDV + ", tenDV=" + tenDV + ", donGia=" + donGia + ", trangThai=" + trangThai + "]";
    }
}
