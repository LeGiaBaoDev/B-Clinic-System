package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.quanlynhakhoa.entity.enums.LoaiGTGT;

/**
 * Bản chụp dòng dịch vụ. Các số tiền suy ra từ dòng do ChiTietHoaDonDAO tính.
 */
public class ChiTietHoaDon {

    private int maCTHD;
    private HoaDon hoaDon;
    private ChiTietPhieuKham chiTietPhieuKham;
    private DichVu dichVu;
    private String tenDichVu;
    private String donViTinh;
    private int soLuong = 1;
    private BigDecimal donGia = BigDecimal.ZERO;
    private LoaiGTGT loaiGTGT = LoaiGTGT.KHONG_CHIU_THUE;
    private BigDecimal thueSuatGTGT;
    private BigDecimal tienGiam = BigDecimal.ZERO;
    private Voucher voucher;
    private String tenKhuyenMai;
    private boolean loaiGiam;
    private BigDecimal giaTriGiam = BigDecimal.ZERO;

    /**
     * Tạo đối tượng rỗng.
     */
    public ChiTietHoaDon() {
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public ChiTietHoaDon(int maCTHD, HoaDon hoaDon, ChiTietPhieuKham chiTiet,
            DichVu dichVu, String tenDichVu, String donViTinh, int soLuong,
            BigDecimal donGia, LoaiGTGT loaiGTGT, BigDecimal thueSuat, BigDecimal tienGiam) {
        setMaCTHD(maCTHD);
        setHoaDon(hoaDon);
        setChiTietPhieuKham(chiTiet);
        setDichVu(dichVu);
        setTenDichVu(tenDichVu);
        setDonViTinh(donViTinh);
        setSoLuong(soLuong);
        setDonGia(donGia);
        setLoaiGTGT(loaiGTGT);
        setThueSuatGTGT(thueSuat);
        setTienGiam(tienGiam);
    }

    /**
     * Tạo bản sao từ đối tượng khác.
     */
    public ChiTietHoaDon(ChiTietHoaDon other) {
        this.maCTHD = other.maCTHD;
        this.hoaDon = other.hoaDon;
        this.chiTietPhieuKham = other.chiTietPhieuKham;
        this.dichVu = other.dichVu;
        this.tenDichVu = other.tenDichVu;
        this.donViTinh = other.donViTinh;
        this.soLuong = other.soLuong;
        this.donGia = other.donGia;
        this.loaiGTGT = other.loaiGTGT;
        this.thueSuatGTGT = other.thueSuatGTGT;
        this.tienGiam = other.tienGiam;
        this.voucher = other.voucher;
        this.tenKhuyenMai = other.tenKhuyenMai;
        this.loaiGiam = other.loaiGiam;
        this.giaTriGiam = other.giaTriGiam;
    }

    public int getMaCTHD() {
        return maCTHD;
    }

    public void setMaCTHD(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Mã chi tiết không hợp lệ.");
        
        }maCTHD = value;
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

    public void setHoaDon(HoaDon value) {
        hoaDon = Objects.requireNonNull(value, "Thiếu hóa đơn.");
    }

    public ChiTietPhieuKham getChiTietPhieuKham() {
        return chiTietPhieuKham;
    }

    public void setChiTietPhieuKham(ChiTietPhieuKham value) {
        chiTietPhieuKham = Objects.requireNonNull(value, "Thiếu dòng điều trị.");
    }

    public DichVu getDichVu() {
        return dichVu;
    }

    public void setDichVu(DichVu value) {
        dichVu = Objects.requireNonNull(value, "Thiếu dịch vụ.");
    }

    public String getTenDichVu() {
        return tenDichVu;
    }

    public void setTenDichVu(String value) {
        tenDichVu = chuoi(value, 150, "Tên dịch vụ");
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String value) {
        donViTinh = chuoi(value, 30, "Đơn vị tính");
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        soLuong = value;
    }

    public BigDecimal getDonGia() {
        return donGia;
    }

    public void setDonGia(BigDecimal value) {
        value = tien(value);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("Đơn giá phải lớn hơn 0.");
        }
        donGia = value;
    }

    public LoaiGTGT getLoaiGTGT() {
        return loaiGTGT;
    }

    public void setLoaiGTGT(LoaiGTGT value) {
        Objects.requireNonNull(value, "Thiếu loại GTGT.");
        BigDecimal rate = value == LoaiGTGT.KHONG_CHIU_THUE ? null : (thueSuatGTGT == null ? BigDecimal.ZERO : thueSuatGTGT);
        loaiGTGT = value;
        thueSuatGTGT = rate;
    }

    public BigDecimal getThueSuatGTGT() {
        return thueSuatGTGT;
    }

    public void setThueSuatGTGT(BigDecimal value) {
        if (loaiGTGT == LoaiGTGT.KHONG_CHIU_THUE) {
            if (value != null) {
                throw new IllegalArgumentException("Không chịu thuế không có thuế suất.");
            }
        } else if (value == null || value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0 || value.scale() > 2) {
            throw new IllegalArgumentException("Thuế suất không hợp lệ.");
        }
        thueSuatGTGT = value;
    }

    public BigDecimal getTienGiam() {
        return tienGiam;
    }

    public void setTienGiam(BigDecimal value) {
        tienGiam = tien(value);
    }

    public Voucher getVoucher() {
        return voucher;
    }

    public void setVoucher(Voucher value) {
        voucher = value;
    }

    public String getTenKhuyenMai() {
        return tenKhuyenMai;
    }

    public void setTenKhuyenMai(String value) {
        tenKhuyenMai = value == null ? null : chuoi(value, 100, "Tên khuyến mãi");
    }

    public boolean isLoaiGiam() {
        return loaiGiam;
    }

    public void setLoaiGiam(boolean value) {
        if (value && giaTriGiam.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Phần trăm giảm vượt 100.");
        
        }loaiGiam = value;
    }

    public BigDecimal getGiaTriGiam() {
        return giaTriGiam;
    }

    public void setGiaTriGiam(BigDecimal value) {
        value = tien(value);
        if (loaiGiam && value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Phần trăm giảm vượt 100.");
        
        }giaTriGiam = value;
    }

    /**
     * Chuẩn hóa số tiền về 2 chữ số thập phân, không âm.
     */
    static BigDecimal tien(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Số tiền không được âm hoặc trống.");
        }
        try {
            value = value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Số tiền tối đa hai chữ số thập phân.");
        }
        if (value.precision() > 18) {
            throw new IllegalArgumentException("Số tiền vượt giới hạn lưu trữ.");
        }
        return value;
    }

    /**
     * Kiểm tra chuỗi không rỗng, không quá dài rồi cắt khoảng trắng.
     */
    private static String chuoi(String value, int max, String label) {
        if (value == null || value.isBlank() || value.trim().length() > max) {
            throw new IllegalArgumentException(label + " không hợp lệ.");
        
        }return value.trim();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof ChiTietHoaDon d && maCTHD > 0 && maCTHD == d.maCTHD;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maCTHD);
    }

    @Override
    public String toString() {
        return "ChiTietHoaDon[maCTHD=" + maCTHD + "]";
    }
}
