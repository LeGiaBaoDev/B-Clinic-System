package com.quanlynhakhoa.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import com.quanlynhakhoa.entity.enums.TrangThaiDonNghiPhep;

/**
 * Đơn xin nghỉ ca; {@code ca} là bản chụp ca (mã, ngày, giờ, nhân viên) tại
 * thời điểm gửi đơn.
 */
public class DonNghiPhep {

    private String maDon;
    private LichLamViec ca;
    private String maTKGui;
    private String lyDo;
    private LocalDateTime ngayGui = LocalDateTime.now();
    private TrangThaiDonNghiPhep trangThai = TrangThaiDonNghiPhep.CHO_DUYET;
    private String maTKXuLy;
    private String nguoiXuLy;
    private LocalDateTime ngayXuLy;
    private String lyDoTuChoi;

    /**
     * Tạo đối tượng rỗng.
     */
    public DonNghiPhep() {
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public DonNghiPhep(String maDon, LichLamViec ca, String maTKGui, String lyDo, LocalDateTime ngayGui,
            TrangThaiDonNghiPhep trangThai, String maTKXuLy, String nguoiXuLy, LocalDateTime ngayXuLy, String lyDoTuChoi) {
        setMaDon(maDon);
        setCa(ca);
        this.maTKGui = maTKGui;
        setLyDo(lyDo);
        setNgayGui(ngayGui);
        setTrangThai(trangThai);
        this.maTKXuLy = maTKXuLy;
        this.nguoiXuLy = nguoiXuLy;
        this.ngayXuLy = ngayXuLy;
        this.lyDoTuChoi = lyDoTuChoi;
    }

    public String getMaDon() {
        return maDon;
    }

    public void setMaDon(String value) {
        if (value != null && !value.matches("DNP\\d{6}")) {
            throw new IllegalArgumentException("Mã đơn nghỉ phép không hợp lệ.");
        }
        maDon = value;
    }

    public LichLamViec getCa() {
        return ca;
    }

    public void setCa(LichLamViec value) {
        ca = Objects.requireNonNull(value, "Thiếu ca nghỉ.");
    }

    public String getMaTKGui() {
        return maTKGui;
    }

    public void setMaTKGui(String value) {
        maTKGui = value;
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String value) {
        if (value == null || value.isBlank() || value.strip().length() > 255) {
            throw new IllegalArgumentException("Lý do bắt buộc nhập, tối đa 255 ký tự.");
        }
        lyDo = value.strip();
    }

    public LocalDateTime getNgayGui() {
        return ngayGui;
    }

    public void setNgayGui(LocalDateTime value) {
        ngayGui = Objects.requireNonNull(value, "Thiếu ngày gửi.");
    }

    public TrangThaiDonNghiPhep getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiDonNghiPhep value) {
        trangThai = Objects.requireNonNull(value, "Thiếu trạng thái.");
    }

    public String getMaTKXuLy() {
        return maTKXuLy;
    }

    public void setMaTKXuLy(String value) {
        maTKXuLy = value;
    }

    public String getNguoiXuLy() {
        return nguoiXuLy;
    }

    public void setNguoiXuLy(String value) {
        nguoiXuLy = value;
    }

    public LocalDateTime getNgayXuLy() {
        return ngayXuLy;
    }

    public void setNgayXuLy(LocalDateTime value) {
        ngayXuLy = value;
    }

    public String getLyDoTuChoi() {
        return lyDoTuChoi;
    }

    public void setLyDoTuChoi(String value) {
        lyDoTuChoi = value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof DonNghiPhep d && maDon != null && maDon.equals(d.maDon);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maDon);
    }

    @Override
    public String toString() {
        return "DonNghiPhep[maDon=" + maDon + ", trangThai=" + trangThai + "]";
    }
}
