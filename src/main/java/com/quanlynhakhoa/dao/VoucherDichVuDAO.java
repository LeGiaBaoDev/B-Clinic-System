package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/** Quản lý phạm vi dịch vụ được áp voucher. */
public class VoucherDichVuDAO {

    /**
     * Gán dịch vụ cho voucher; voucher đã dùng thì phải tạo chương trình mới.
     */
    public void ganDichVu(String maVoucher, List<String> maDichVu) {
        Set<String> ids = chuanHoa(maDichVu);
        JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:voucher:" + maVoucher);
            if (!JdbcHelper.exists(c, "SELECT 1 FROM Voucher WITH(UPDLOCK,HOLDLOCK) WHERE maVoucher=?", maVoucher)) {
                throw new BusinessException("Voucher không tồn tại.");
            }
            if (JdbcHelper.exists(c, "SELECT 1 FROM ChiTietHoaDon WHERE maVoucher=?", maVoucher)) {
                throw new BusinessException("Voucher đã dùng; hãy tạo voucher mới.");
            }
            thayDichVu(c, maVoucher, ids);
            NhatKy.ghi(c, "GAN_VOUCHER_DICH_VU", maVoucher);
            return null;
        });
    }

    /**
     * Lấy mã các dịch vụ đang gắn với voucher.
     */
    public Set<String> layMaDichVu(String maVoucher) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return new LinkedHashSet<>(JdbcHelper.query(c,
                    "SELECT maDV FROM VoucherDichVu WHERE maVoucher=? ORDER BY maDV",
                    r -> r.getString(1), maVoucher));
        });
    }

    /**
     * Chuẩn hóa danh sách mã dịch vụ, bỏ trùng, lỗi nếu trống.
     */
    static Set<String> chuanHoa(List<String> maDichVu) {
        if (maDichVu == null || maDichVu.isEmpty() || maDichVu.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException("Phải chọn dịch vụ áp dụng.");
        }
        return new LinkedHashSet<>(maDichVu);
    }

    /**
     * Thay danh sách dịch vụ của voucher trong giao dịch của người gọi.
     */
    static void thayDichVu(Connection c, String maVoucher, Set<String> maDichVu) throws SQLException {
        for (String maDV : maDichVu) {
            if (!JdbcHelper.exists(c, "SELECT 1 FROM DichVu WITH(UPDLOCK,HOLDLOCK) WHERE maDV=? AND (trangThai=1"
                    + " OR EXISTS(SELECT 1 FROM VoucherDichVu WHERE maVoucher=? AND maDV=?))",
                    maDV, maVoucher, maDV)) {
                throw new BusinessException("Dịch vụ " + maDV + " không tồn tại hoặc đã ngừng cung cấp.");
            }
        }
        JdbcHelper.update(c, "DELETE FROM VoucherDichVu WHERE maVoucher=?", maVoucher);
        for (String maDV : maDichVu) {
            JdbcHelper.update(c, "INSERT INTO VoucherDichVu(maVoucher,maDV) VALUES(?,?)", maVoucher, maDV);
        }
    }
}
