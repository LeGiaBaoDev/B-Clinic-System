package com.quanlynhakhoa.entity;

import com.quanlynhakhoa.entity.enums.TrangThaiPhieuKham;
import com.quanlynhakhoa.util.DinhDang;

import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;
import java.util.Objects;

public class PhieuKham {

    /** Các ô lâm sàng của màn khám, mỗi ô một cột. Quá độ dài thì báo lỗi, không cắt. */
    public record LamSang(String trieuChung, String thoiGian, String mucDoDau, String dauHieu, String chanDoan,
            String viTriRang, String kemTheo, java.time.LocalDate ngayTaiKham, java.time.LocalTime gioTaiKham,
            String noiDungTaiKham, String maNVXacNhanTienSu, LocalDateTime ngayXacNhanTienSu,
            String dienTien, String chiDinhCanLamSang) {

        /** Dạng cũ chưa có diễn tiến và chỉ định cận lâm sàng. */
        public LamSang(String trieuChung, String thoiGian, String mucDoDau, String dauHieu, String chanDoan,
                String viTriRang, String kemTheo, java.time.LocalDate ngayTaiKham, java.time.LocalTime gioTaiKham,
                String noiDungTaiKham, String maNVXacNhanTienSu, LocalDateTime ngayXacNhanTienSu) {
            this(trieuChung, thoiGian, mucDoDau, dauHieu, chanDoan, viTriRang, kemTheo, ngayTaiKham, gioTaiKham,
                    noiDungTaiKham, maNVXacNhanTienSu, ngayXacNhanTienSu, null, null);
        }

        public LamSang {
            trieuChung = DinhDang.toiDa(trieuChung, 500, "Triệu chứng");
            thoiGian = DinhDang.toiDa(thoiGian, 100, "Thời gian xuất hiện");
            mucDoDau = DinhDang.toiDa(mucDoDau, 50, "Mức độ đau");
            dauHieu = DinhDang.toiDa(dauHieu, 500, "Dấu hiệu lâm sàng");
            chanDoan = DinhDang.toiDa(chanDoan, 500, "Chẩn đoán");
            viTriRang = DinhDang.toiDa(viTriRang, 200, "Vị trí răng");
            kemTheo = DinhDang.toiDa(kemTheo, 500, "Ghi chú kèm theo");
            noiDungTaiKham = DinhDang.toiDa(noiDungTaiKham, 500, "Nội dung tái khám");
            chiDinhCanLamSang = DinhDang.toiDa(chiDinhCanLamSang, 400, "Chỉ định cận lâm sàng");
        }

        /** Triệu chứng kèm thời gian, mức độ đau và dấu hiệu, để hiển thị một dòng. */
        public String moTaTrieuChung() {
            String dau = mucDoDau == null ? null
                    : mucDoDau.equalsIgnoreCase("Không đau") ? "không đau" : "đau " + mucDoDau.toLowerCase();
            return ghep(trieuChung, thoiGian, dau,
                    dienTien == null ? null : "diễn tiến " + dienTien.toLowerCase(), dauHieu);
        }

        /** Chẩn đoán kèm vị trí răng và ghi chú kèm theo, để hiển thị một dòng. */
        public String moTaChanDoan() {
            return ghep(chanDoan, viTriRang, kemTheo,
                    chiDinhCanLamSang == null || chiDinhCanLamSang.isBlank() ? null : "Chỉ định: " + chiDinhCanLamSang);
        }

        private static String ghep(String... phan) {
            return java.util.Arrays.stream(phan).filter(x -> x != null && !x.isBlank())
                    .collect(java.util.stream.Collectors.joining(" · "));
        }
    }

    private LamSang lamSang;
    private String maPK;
    private LocalDateTime ngayLap = LocalDateTime.now();
    private TrangThaiPhieuKham trangThai = TrangThaiPhieuKham.CHO_KHAM;
    private String loiDan;
    private HoSoBenhAn hoSoBenhAn;
    private LichHen lichHen;
    private NhanVien leTan;
    private NhanVien nhaSiPhuTrach;
    private LocalDateTime ngayBatDauKham;
    private LocalDateTime ngayHoanTat;

    public PhieuKham() {
    }

    public PhieuKham(String maPK, LocalDateTime ngayLap, TrangThaiPhieuKham trangThai, String loiDan, HoSoBenhAn hoSoBenhAn, LichHen lichHen, NhanVien leTan) {
        setMaPK(maPK);
        setNgayLap(ngayLap);
        setTrangThai(trangThai);
        setLoiDan(loiDan);
        setHoSoBenhAn(hoSoBenhAn);
        setLichHen(lichHen);
        setLeTan(leTan);
    }

    public PhieuKham(PhieuKham other) {
        this.maPK = other.maPK;
        this.ngayLap = other.ngayLap;
        this.trangThai = other.trangThai;
        this.loiDan = other.loiDan;
        this.lamSang = other.lamSang;
        this.hoSoBenhAn = other.hoSoBenhAn;
        this.lichHen = other.lichHen;
        this.leTan = other.leTan;
        this.nhaSiPhuTrach=other.nhaSiPhuTrach;
        this.ngayBatDauKham=other.ngayBatDauKham;this.ngayHoanTat=other.ngayHoanTat;
    }

    public String getMaPK() {
        return maPK;
    }

    public void setMaPK(String maPK) {
        if (maPK != null && !maPK.matches("PK\\d{9}")) {
            throw new IllegalArgumentException("Mã phiếu khám không đúng định dạng");
        }
        this.maPK = maPK;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime ngayLap) {
        if (ngayLap == null) {
            throw new IllegalArgumentException("Ngày lập không được để trống");
        }
        this.ngayLap = ngayLap;
    }

    public TrangThaiPhieuKham getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiPhieuKham trangThai) {
        if (trangThai == null) {
            throw new IllegalArgumentException("Trạng thái phiếu khám không được để trống");
        }
        this.trangThai = trangThai;
    }

    public String getLoiDan() {
        return loiDan;
    }

    public void setLoiDan(String loiDan) {
        this.loiDan = DinhDang.toiDa(loiDan, DinhDang.NOI_DUNG_TOI_DA, "Lời dặn");
    }

    /** Null với phiếu chưa khám xong hoặc phiếu cũ (khi đó chỉ có chuỗi nối trong ChiTietPhieuKham). */
    public LamSang getLamSang() {
        return lamSang;
    }

    public void setLamSang(LamSang lamSang) {
        this.lamSang = lamSang;
    }

    public HoSoBenhAn getHoSoBenhAn() {
        return hoSoBenhAn;
    }

    public void setHoSoBenhAn(HoSoBenhAn hoSoBenhAn) {
        if (hoSoBenhAn == null) {
            throw new IllegalArgumentException("Phiếu khám phải gắn với hồ sơ bệnh án");
        }
        this.hoSoBenhAn = hoSoBenhAn;
    }

    public LichHen getLichHen() {
        return lichHen;
    }

    public void setLichHen(LichHen lichHen) {
        this.lichHen = lichHen;
    }

    public NhanVien getLeTan() {
        return leTan;
    }

    public void setLeTan(NhanVien leTan) {
        this.leTan = leTan;
    }

    public boolean isDaKhoa() {
        return trangThai == TrangThaiPhieuKham.HOAN_TAT;
    }

    public NhanVien getNhaSiPhuTrach() { return nhaSiPhuTrach; }
    public void setNhaSiPhuTrach(NhanVien value) {
        if(value!=null && (value.getMaNV()==null || !value.getMaNV().startsWith("NS"))) throw new IllegalArgumentException("Người phụ trách phải là nha sĩ.");
        nhaSiPhuTrach=value;
    }
    public LocalDateTime getNgayBatDauKham() { return ngayBatDauKham; }
    public void setNgayBatDauKham(LocalDateTime value) {
        if(value!=null && (value.isBefore(ngayLap) || ngayHoanTat!=null && value.isAfter(ngayHoanTat))) throw new IllegalArgumentException("Thời gian bắt đầu khám không hợp lệ.");
        ngayBatDauKham=value;
    }
    public LocalDateTime getNgayHoanTat() { return ngayHoanTat; }
    public void setNgayHoanTat(LocalDateTime value) {
        if(value!=null && (value.isBefore(ngayLap) || ngayBatDauKham!=null && value.isBefore(ngayBatDauKham))) throw new IllegalArgumentException("Thời gian hoàn tất không hợp lệ.");
        ngayHoanTat=value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PhieuKham other)) {
            return false;
        }
        return maPK != null && maPK.equals(other.maPK);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPK);
    }

    @Override
    public String toString() {
        return "PhieuKham[maPK=" + maPK + ", ngayLap=" + ngayLap + ", trangThai=" + trangThai + "]";
    }
}
