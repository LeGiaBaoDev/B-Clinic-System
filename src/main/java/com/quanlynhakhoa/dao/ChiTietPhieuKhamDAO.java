package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.ChiTietPhieuKham;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.enums.LoaiGTGT;
import com.quanlynhakhoa.entity.enums.TrangThaiPhieuKham;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Chi tiết điều trị chỉ thêm khi đang khám, không có API sửa hoặc xóa.
 */
public class ChiTietPhieuKhamDAO {

    private static final String SQL_SELECT = """
            SELECT maCTPK, trieuChung, chanDoan, donGia, soLuong, donViTinh,
                   mucThueGTGT, ketQuaDieuTri, maPK, maDV, maNV_NhaSi, loaiGTGT, rangSo, tinhTrangRang, rangConLai
            FROM ChiTietPhieuKham
            """;

    /**
     * Lấy chi tiết điều trị của phiếu khám, chỉ nha sĩ và quản lý có quyền xem
     * phiếu.
     */
    public List<ChiTietPhieuKham> layTheoPhieuKham(String maPK) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI, VaiTro.QUANLY);
            PhieuKham pk = new PhieuKhamDAO().layTheoMa(c, maPK, true);
            yeuCau(pk != null, "Phiếu khám không tồn tại.");
            PhieuKhamDAO.kiemTraQuyen(pk, actor);
            return JdbcHelper.query(c, SQL_SELECT + " WHERE maPK=? ORDER BY maCTPK",
                    r -> mapRow(c, r), maPK);
        });
    }

    /**
     * Dòng tính tiền không có triệu chứng hay chẩn đoán, dành cho lễ tân.
     */
    public record DongThanhToan(int maCTPK, String maDV, String tenDV, String donViTinh,
            int soLuong, BigDecimal donGia, BigDecimal mucThueGTGT,
            BigDecimal thanhTien, BigDecimal tienThue) {

    }

    /**
     * Thêm chi tiết điều trị vào phiếu đang khám, chỉ nha sĩ.
     */
    public boolean them(ChiTietPhieuKham ct) {
        yeuCau(ct != null && ct.getPhieuKham() != null, "Thiếu phiếu khám.");
        return JdbcHelper.transaction(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI);
            MaSinh.khoa(c, "BClinic:kham");
            PhieuKham pk = new PhieuKhamDAO().layTheoMa(c, ct.getPhieuKham().getMaPK(), true);
            yeuCau(pk != null, "Phiếu khám không tồn tại.");
            PhieuKhamDAO.kiemTraQuyen(pk, actor);
            them(c, pk, ct, actor);
            NhatKy.ghi(c, "THEM_CHI_TIET_KHAM", pk.getMaPK());
            return true;
        });
    }

    /**
     * Kiểm tra rồi ghi chi tiết điều trị, lấy đơn giá và thuế từ dịch vụ.
     */
    void them(Connection c, PhieuKham pk, ChiTietPhieuKham ct, Actor actor) throws SQLException {
        yeuCau(pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM,
                "Chỉ thêm điều trị khi phiếu đang khám.");
        yeuCau(ct.getDichVu() != null && ct.getSoLuong() > 0
                && ct.getDonViTinh() != null && !ct.getDonViTinh().isBlank(),
                "Chi tiết khám thiếu dịch vụ, đơn vị tính hoặc số lượng.");

        DichVu dv = new DichVuDAO().layTheoMa(c, ct.getDichVu().getMaDV());
        yeuCau(dv != null && dv.isTrangThai(), "Dịch vụ không hoạt động.");
        String rangSo = com.quanlynhakhoa.util.SoRang.chuanHoa(ct.getRangSo());
        yeuCau(rangSo == null || com.quanlynhakhoa.util.SoRang.dem(rangSo) == ct.getSoLuong(),
                "Số lượng phải bằng số răng đã chọn (" + dv.getTenDV() + ").");
        String tinhTrang = com.quanlynhakhoa.util.DinhDang.toiDa(ct.getTinhTrangRang(), 200, "Tình trạng răng");
        String rangConLai = com.quanlynhakhoa.util.SoRang.chuanHoa(ct.getRangConLai());
        if (rangConLai != null) {
            yeuCau(rangSo != null, "Chọn răng làm hôm nay trước khi ghi răng làm lần sau (" + dv.getTenDV() + ").");
            var homNay = com.quanlynhakhoa.util.SoRang.tach(rangSo);
            yeuCau(com.quanlynhakhoa.util.SoRang.tach(rangConLai).stream().noneMatch(homNay::contains),
                    "Răng làm lần sau không được trùng răng làm hôm nay (" + dv.getTenDV() + ").");
        }

        NhanVien nhaSi = ct.getNhaSi() == null
                ? new NhanVienDAO().layTheoMa(c, actor.maNV())
                : ct.getNhaSi();
        yeuCau(nhaSi != null && JdbcHelper.exists(c,
                "SELECT 1 FROM TaiKhoan WHERE maNV=? AND vaiTro='NHASI' AND trangThai=1",
                nhaSi.getMaNV()), "Nha sĩ thực hiện không hợp lệ hoặc đã ngừng hoạt động.");
        int thue = LoaiDichVuDAO.thue(dv.getLoaiDichVu().getMucThueGTGT());

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ChiTietPhieuKham(maPK,maDV,maNV_NhaSi,trieuChung,chanDoan,"
                + "ketQuaDieuTri,donViTinh,soLuong,donGia,mucThueGTGT,loaiGTGT,rangSo,tinhTrangRang,rangConLai)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            JdbcHelper.bind(ps, pk.getMaPK(), dv.getMaDV(), nhaSi.getMaNV(), ct.getTrieuChung(),
                    ct.getChanDoan(), ct.getKetQuaDieuTri(), ct.getDonViTinh(), ct.getSoLuong(),
                    dv.getDonGia(), thue, dv.getLoaiDichVu().getLoaiGTGT().name(), rangSo, tinhTrang, rangConLai);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    ct.setMaCTPK(keys.getInt(1));
                }
            }
        }
        ct.setNhaSi(nhaSi);
        ct.setRangSo(rangSo);
        ct.setTinhTrangRang(tinhTrang);
        ct.setRangConLai(rangConLai);
        ct.setDonGia(dv.getDonGia());
        ct.setMucThueGTGT(BigDecimal.valueOf(thue));
        ct.setLoaiGTGT(dv.getLoaiDichVu().getLoaiGTGT());
    }

    /**
     * Tính thành tiền chưa thuế.
     */
    public static BigDecimal tinhThanhTien(BigDecimal donGia, int soLuong) {
        return donGia.multiply(BigDecimal.valueOf(soLuong));
    }

    /**
     * Tính tổng thành tiền chưa thuế của danh sách.
     */
    public static BigDecimal tinhTongThanhTien(List<ChiTietPhieuKham> ds) {
        return ds.stream().map(ct -> tinhThanhTien(ct.getDonGia(), ct.getSoLuong()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Tính thuế của một khoản tiền theo thuế suất, làm tròn đồng.
     */
    public static BigDecimal tinhTienThue(BigDecimal tien, BigDecimal thueSuat) {
        return tien.multiply(thueSuat).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    /**
     * Chuyển một dòng kết quả thành chi tiết phiếu khám.
     */
    private ChiTietPhieuKham mapRow(Connection c, ResultSet r) throws SQLException {
        ChiTietPhieuKham result = new ChiTietPhieuKham(
                r.getInt("maCTPK"),
                r.getString("trieuChung"),
                r.getString("chanDoan"),
                r.getBigDecimal("donGia"),
                r.getInt("soLuong"),
                r.getString("donViTinh"),
                r.getBigDecimal("mucThueGTGT"),
                r.getString("ketQuaDieuTri"),
                new PhieuKhamDAO().layTheoMa(c, r.getString("maPK"), false),
                new DichVuDAO().layTheoMa(c, r.getString("maDV")),
                new NhanVienDAO().layTheoMa(c, r.getString("maNV_NhaSi")));
        result.setLoaiGTGT(LoaiGTGT.valueOf(r.getString("loaiGTGT")));
        result.setRangSo(r.getString("rangSo"));
        result.setTinhTrangRang(r.getString("tinhTrangRang"));
        result.setRangConLai(r.getString("rangConLai"));
        return result;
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
