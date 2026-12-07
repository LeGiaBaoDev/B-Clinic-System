package com.quanlynhakhoa.entity;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.stream.Stream;

import com.quanlynhakhoa.entity.enums.LoaiGTGT;
import com.quanlynhakhoa.util.DinhDang;

/**
 * Một dòng thủ thuật trong phiếu khám (dịch vụ, răng, số lượng, giá).
 */
public class ChiTietPhieuKham {

    private int maCTPK;
    private String trieuChung;
    private String chanDoan;
    private BigDecimal donGia = BigDecimal.ZERO;
    private int soLuong;
    private String donViTinh;
    private BigDecimal mucThueGTGT = BigDecimal.ZERO;
    private LoaiGTGT loaiGTGT = LoaiGTGT.KHONG_CHIU_THUE;
    private String ketQuaDieuTri;
    /**
     * Răng số theo FDI ("16,17,26"); số lượng bằng số răng. Null khi thủ thuật
     * không gắn răng.
     */
    private String rangSo;
    private String tinhTrangRang;
    /**
     * Răng của kế hoạch chưa làm hôm nay, hẹn lần sau ("26,27"); không tính vào
     * số lượng và hóa đơn.
     */
    private String rangConLai;
    private PhieuKham phieuKham;
    private DichVu dichVu;
    private NhanVien nhaSi;

    /**
     * Tạo đối tượng rỗng.
     */
    public ChiTietPhieuKham() {
    }

    /**
     * Tạo đối tượng và kiểm tra dữ liệu đầu vào.
     */
    public ChiTietPhieuKham(int maCTPK, String trieuChung, String chanDoan, BigDecimal donGia, int soLuong, String donViTinh, BigDecimal mucThueGTGT, String ketQuaDieuTri, PhieuKham phieuKham, DichVu dichVu, NhanVien nhaSi) {
        setMaCTPK(maCTPK);
        setTrieuChung(trieuChung);
        setChanDoan(chanDoan);
        setDonGia(donGia);
        setSoLuong(soLuong);
        setDonViTinh(donViTinh);
        setMucThueGTGT(mucThueGTGT);
        setKetQuaDieuTri(ketQuaDieuTri);
        setPhieuKham(phieuKham);
        setDichVu(dichVu);
        setNhaSi(nhaSi);
    }

    /**
     * Tạo bản sao từ đối tượng khác.
     */
    public ChiTietPhieuKham(ChiTietPhieuKham other) {
        this.maCTPK = other.maCTPK;
        this.trieuChung = other.trieuChung;
        this.chanDoan = other.chanDoan;
        this.donGia = other.donGia;
        this.soLuong = other.soLuong;
        this.donViTinh = other.donViTinh;
        this.mucThueGTGT = other.mucThueGTGT;
        this.loaiGTGT = other.loaiGTGT;
        this.ketQuaDieuTri = other.ketQuaDieuTri;
        this.rangSo = other.rangSo;
        this.tinhTrangRang = other.tinhTrangRang;
        this.rangConLai = other.rangConLai;
        this.phieuKham = other.phieuKham;
        this.dichVu = other.dichVu;
        this.nhaSi = other.nhaSi;
    }

    /**
     * Ghép tên thủ thuật với răng đã làm và răng hẹn lần sau để hiển thị.
     */
    public String tenKemRang() {
        StringBuilder sb = new StringBuilder(dichVu == null ? "—" : dichVu.getTenDV());
        if (rangSo != null) {
            sb.append(" (").append(com.quanlynhakhoa.util.SoRang.hienThi(rangSo)).append(')');
        }
        if (rangConLai != null) {
            sb.append(" · lần sau: ").append(com.quanlynhakhoa.util.SoRang.hienThi(rangConLai));
        }
        return sb.toString();
    }

    /**
     * Ghép tên thủ thuật, răng và tình trạng răng để hiển thị đầy đủ.
     */
    public String tenDayDu() {
        return tinhTrangRang == null ? tenKemRang() : tenKemRang() + " · tình trạng: " + tinhTrangRang;
    }

    public String getRangConLai() {
        return rangConLai;
    }

    public void setRangConLai(String rangConLai) {
        this.rangConLai = rangConLai == null || rangConLai.isBlank() ? null : rangConLai.trim();
    }

    public String getRangSo() {
        return rangSo;
    }

    public void setRangSo(String rangSo) {
        this.rangSo = rangSo == null || rangSo.isBlank() ? null : rangSo.trim();
    }

    public String getTinhTrangRang() {
        return tinhTrangRang;
    }

    public void setTinhTrangRang(String tinhTrangRang) {
        this.tinhTrangRang = tinhTrangRang == null || tinhTrangRang.isBlank() ? null : tinhTrangRang.trim();
    }

    public int getMaCTPK() {
        return maCTPK;
    }

    public void setMaCTPK(int maCTPK) {
        this.maCTPK = maCTPK;
    }

    public String getTrieuChung() {
        return trieuChung;
    }

    public void setTrieuChung(String trieuChung) {
        // tùy chọn: nội dung lâm sàng nay lưu ở PhieuKham.LamSang; cột này chỉ còn dữ liệu phiếu cũ
        this.trieuChung = DinhDang.toiDa(trieuChung, DinhDang.NOI_DUNG_TOI_DA, "Triệu chứng");
    }

    public String getChanDoan() {
        return chanDoan;
    }

    public void setChanDoan(String chanDoan) {
        // tùy chọn: nội dung lâm sàng nay lưu ở PhieuKham.LamSang; cột này chỉ còn dữ liệu phiếu cũ
        this.chanDoan = DinhDang.toiDa(chanDoan, DinhDang.NOI_DUNG_TOI_DA, "Chẩn đoán");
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

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        this.soLuong = soLuong;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        if (donViTinh == null || donViTinh.isBlank()) {
            throw new IllegalArgumentException("Đơn vị tính không được rỗng");
        }
        this.donViTinh = donViTinh.trim();
    }

    public LoaiGTGT getLoaiGTGT() {
        return loaiGTGT;
    }

    public void setLoaiGTGT(LoaiGTGT value) {
        if (value == null || value == LoaiGTGT.KHONG_CHIU_THUE && mucThueGTGT.signum() != 0) {
            throw new IllegalArgumentException("Loại GTGT không khớp thuế suất.");
        }
        loaiGTGT = value;
    }

    public BigDecimal getMucThueGTGT() {
        return mucThueGTGT;
    }

    public void setMucThueGTGT(BigDecimal value) {
        if (value == null || Stream.of(0, 5, 10).noneMatch(muc -> value.compareTo(BigDecimal.valueOf(muc)) == 0)) {
            throw new IllegalArgumentException("Mức thuế GTGT chỉ nhận 0, 5 hoặc 10");
        }
        mucThueGTGT = value;
        if (value.signum() > 0) {
            loaiGTGT = LoaiGTGT.CHIU_THUE;
        }
    }

    public String getKetQuaDieuTri() {
        return ketQuaDieuTri;
    }

    public void setKetQuaDieuTri(String ketQuaDieuTri) {
        this.ketQuaDieuTri = (ketQuaDieuTri == null || ketQuaDieuTri.isBlank()) ? null : ketQuaDieuTri.trim();
    }

    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    public void setPhieuKham(PhieuKham phieuKham) {
        if (phieuKham == null) {
            throw new IllegalArgumentException("Chi tiết phải thuộc một phiếu khám");
        }
        this.phieuKham = phieuKham;
    }

    public DichVu getDichVu() {
        return dichVu;
    }

    public void setDichVu(DichVu dichVu) {
        if (dichVu == null) {
            throw new IllegalArgumentException("Phải chọn dịch vụ");
        }
        this.dichVu = dichVu;
    }

    public NhanVien getNhaSi() {
        return nhaSi;
    }

    public void setNhaSi(NhanVien nhaSi) {
        if (nhaSi == null) {
            throw new IllegalArgumentException("Phải có nha sĩ chỉ định");
        }
        this.nhaSi = nhaSi;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChiTietPhieuKham other)) {
            return false;
        }
        return maCTPK == other.maCTPK;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maCTPK);
    }

    @Override
    public String toString() {
        return "ChiTietPhieuKham[maCTPK=" + maCTPK + ", chanDoan=" + chanDoan + ", soLuong=" + soLuong + "]";
    }
}
