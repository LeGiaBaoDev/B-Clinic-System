package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

import com.quanlynhakhoa.entity.enums.TrangThaiBuoiDieuTri;

/**
 * Một buổi của đợt điều trị (khóa chính maDot + maBuoi).
 */
public class DotDieuTriBuoi {

    private String maDot;
    private int maBuoi;
    private String maPK;
    private LocalDate ngayDuKien;
    private TrangThaiBuoiDieuTri trangThai = TrangThaiBuoiDieuTri.CHUA_KHAM;
    private BigDecimal chiPhi = BigDecimal.ZERO;
    private String rangDuKien;
    private String noiDung;
    private LocalTime gioDuKien;
    private String maLH;

    /**
     * Tạo đối tượng rỗng.
     */
    public DotDieuTriBuoi() {
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public DotDieuTriBuoi(String maDot, int maBuoi, String maPK, LocalDate ngayDuKien, TrangThaiBuoiDieuTri trangThai,
            BigDecimal chiPhi, String rangDuKien, String noiDung, LocalTime gioDuKien, String maLH) {
        this.maDot = maDot;
        setMaBuoi(maBuoi);
        this.maPK = maPK;
        setNgayDuKien(ngayDuKien);
        setTrangThai(trangThai);
        setChiPhi(chiPhi);
        this.rangDuKien = rangDuKien;
        this.noiDung = noiDung;
        this.gioDuKien = gioDuKien;
        this.maLH = maLH;
    }

    public String getMaDot() {
        return maDot;
    }

    public void setMaDot(String value) {
        maDot = value;
    }

    public int getMaBuoi() {
        return maBuoi;
    }

    public void setMaBuoi(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Số buổi phải lớn hơn 0.");
        
        }maBuoi = value;
    }

    public String getMaPK() {
        return maPK;
    }

    public void setMaPK(String value) {
        maPK = value;
    }

    public LocalDate getNgayDuKien() {
        return ngayDuKien;
    }

    public void setNgayDuKien(LocalDate value) {
        ngayDuKien = Objects.requireNonNull(value, "Thiếu ngày dự kiến.");
    }

    public TrangThaiBuoiDieuTri getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiBuoiDieuTri value) {
        trangThai = Objects.requireNonNull(value, "Thiếu trạng thái.");
    }

    public BigDecimal getChiPhi() {
        return chiPhi;
    }

    public void setChiPhi(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Chi phí không được âm.");
        }
        chiPhi = value;
    }

    public String getRangDuKien() {
        return rangDuKien;
    }

    public void setRangDuKien(String value) {
        rangDuKien = value;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String value) {
        noiDung = value;
    }

    public LocalTime getGioDuKien() {
        return gioDuKien;
    }

    public void setGioDuKien(LocalTime value) {
        gioDuKien = value;
    }

    public String getMaLH() {
        return maLH;
    }

    public void setMaLH(String value) {
        maLH = value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof DotDieuTriBuoi b && maDot != null && maDot.equals(b.maDot) && maBuoi == b.maBuoi;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDot, maBuoi);
    }

    @Override
    public String toString() {
        return "DotDieuTriBuoi[maDot=" + maDot + ", maBuoi=" + maBuoi + "]";
    }
}
