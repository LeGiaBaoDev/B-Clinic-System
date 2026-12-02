package com.quanlynhakhoa.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.Voucher;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Truy vấn và lưu voucher giảm giá, gắn với dịch vụ.
 */

public class VoucherDAO {

    /**
     * Gợi ý mã voucher còn trống, không giữ chỗ.
     */
    public String layMaDuKien() {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return MaSinh.maMoi(c, MaSinh.Bang.VOUCHER, null);
        });
    }

    /**
     * Lấy mã voucher đã dùng trên hóa đơn để khóa chỉnh sửa.
     */
    public Set<String> layMaDaSuDung() {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return new HashSet<>(JdbcHelper.query(c,
                    "SELECT DISTINCT maVoucher FROM ChiTietHoaDon WHERE maVoucher IS NOT NULL",
                    r -> r.getString(1)));
        });
    }

    private static final String SQL_SELECT = """
            SELECT maVoucher, tenVoucher, loaiGiam, giaGiam, giaTriGiamToiDa,
                   ngayBatDau, ngayKetThuc, trangThai
            FROM Voucher
            """;

    /**
     * Lấy tất cả voucher.
     */
    public List<Voucher> layTatCa() {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return JdbcHelper.query(c, SQL_SELECT + " ORDER BY maVoucher", this::mapRow);
        });
    }

    /**
     * Lấy voucher theo mã.
     */
    public Voucher layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return layTheoMa(c, ma);
        });
    }

    /**
     * Lấy voucher theo mã trên kết nối có sẵn.
     */
    Voucher layTheoMa(Connection c, String ma) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maVoucher=?", this::mapRow, ma);
    }

    /**
     * Lấy voucher còn hiệu lực trong ngày.
     */
    public List<Voucher> layConHieuLuc(LocalDate ngay) {
        yeuCau(ngay != null, "Thiếu ngày áp dụng.");
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY, VaiTro.LETAN);
            return JdbcHelper.query(c, SQL_SELECT
                    + " WHERE trangThai=1 AND ? BETWEEN ngayBatDau AND ngayKetThuc"
                    + " ORDER BY maVoucher",
                    this::mapRow, ngay);
        });
    }

    /**
     * Thêm voucher mới.
     */
    public boolean them(Voucher v) {
        return luu(v, true, null);
    }

    /**
     * Cập nhật thông tin voucher, giữ dịch vụ đã gắn.
     */
    public boolean capNhat(Voucher v) {
        return luu(v, false, null);
    }

    /**
     * Thêm voucher và gắn dịch vụ trong một giao dịch.
     */
    public boolean them(Voucher v, List<String> maDichVu) {
        return luu(v, true, VoucherDichVuDAO.chuanHoa(maDichVu));
    }

    /**
     * Sửa voucher và thay danh sách dịch vụ trong một giao dịch.
     */
    public boolean capNhat(Voucher v, List<String> maDichVu) {
        return luu(v, false, VoucherDichVuDAO.chuanHoa(maDichVu));
    }

    /**
     * Lưu voucher; danh sách dịch vụ null thì không đổi dịch vụ đã gắn.
     */
    private boolean luu(Voucher v, boolean themMoi, Set<String> maDichVu) {
        String maDaLuu = JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:thanh-toan");
            new Voucher(v.getMaVoucher(), v.getTenVoucher(), v.isLoaiGiam(), v.getGiaGiam(),
                    v.getGiaTriGiamToiDa(), v.getNgayBatDau(), v.getNgayKetThuc(), v.isTrangThai());

            if (!themMoi) {
                yeuCau(!JdbcHelper.exists(c,
                        "SELECT 1 FROM ChiTietHoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maVoucher=?",
                        v.getMaVoucher()),
                        "Voucher đã dùng; chỉ được vô hiệu hóa để giữ lịch sử.");
            }

            String ma = themMoi ? MaSinh.maMoi(c, MaSinh.Bang.VOUCHER, null) : v.getMaVoucher();
            Object cap = v.getGiaTriGiamToiDa().signum() == 0 ? null
                    : v.getGiaTriGiamToiDa();
            Object[] args = {
                v.getTenVoucher(), v.isLoaiGiam() ? 1 : 0, v.getGiaGiam(),
                cap, v.getNgayBatDau(), v.getNgayKetThuc(), v.isTrangThai(), ma
            };
            int rows = JdbcHelper.update(c, themMoi
                    ? "INSERT INTO Voucher(tenVoucher,loaiGiam,giaGiam,giaTriGiamToiDa,"
                    + "ngayBatDau,ngayKetThuc,trangThai,maVoucher) VALUES(?,?,?,?,?,?,?,?)"
                    : "UPDATE Voucher SET tenVoucher=?,loaiGiam=?,giaGiam=?,giaTriGiamToiDa=?,"
                    + "ngayBatDau=?,ngayKetThuc=?,trangThai=? WHERE maVoucher=?",
                    args);
            if (rows == 1) {
                if (maDichVu != null) {
                    VoucherDichVuDAO.thayDichVu(c, ma, maDichVu);
                }
                NhatKy.ghi(c, themMoi ? "THEM_VOUCHER" : "CAP_NHAT_VOUCHER", ma);
            }
            return rows == 1 ? ma : null;
        });
        // Chỉ công bố mã sau khi cả dữ liệu và nhật ký đã commit thành công.
        if (maDaLuu == null) {
            return false;
        }
        v.setMaVoucher(maDaLuu);
        return true;
    }

    /**
     * Xóa voucher chưa dùng.
     */
    public boolean xoa(String ma) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:thanh-toan");
            boolean ok = JdbcHelper.update(c, "UPDATE Voucher SET trangThai=0 WHERE maVoucher=?", ma) == 1;
            if (ok) {
                NhatKy.ghi(c, "VO_HIEU_VOUCHER", ma);
            }
            return ok;
        });
    }

    /**
     * Tính tiền giảm của voucher trên một tổng, không vượt tổng đó.
     */
    public static BigDecimal tinhTienGiam(Voucher v, BigDecimal tong) {
        if (tong == null || tong.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal giam = v.getGiaGiam();
        if (v.isLoaiGiam()) {
            giam = ChiTietPhieuKhamDAO.tinhTienThue(tong, giam);
            if (v.getGiaTriGiamToiDa().signum() > 0) {
                giam = giam.min(v.getGiaTriGiamToiDa());
            }
        }
        return giam.min(tong);
    }

    /**
     * Chuyển một dòng kết quả thành voucher.
     */
    private Voucher mapRow(ResultSet r) throws SQLException {
        return new Voucher(
                r.getString("maVoucher"),
                r.getString("tenVoucher"),
                r.getBoolean("loaiGiam"),
                r.getBigDecimal("giaGiam"),
                r.getBigDecimal("giaTriGiamToiDa"),
                r.getObject("ngayBatDau", LocalDate.class),
                r.getObject("ngayKetThuc", LocalDate.class),
                r.getBoolean("trangThai"));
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
