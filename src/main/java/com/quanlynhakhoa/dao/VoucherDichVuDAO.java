package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.dao.support.*;
import com.quanlynhakhoa.entity.*;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.sql.*;
import java.util.*;

public class VoucherDichVuDAO {
    /** Gán phạm vi trong một transaction; đã dùng thì tạo chương trình mới thay vì sửa lịch sử. */
    public void ganDichVu(String maVoucher,List<String> maDichVu) {
        Set<String> ids=chuanHoa(maDichVu);
        JdbcHelper.transaction(c->{
            PhanQuyen.quyen(c,VaiTro.QUANLY);MaSinh.khoa(c,"BClinic:voucher:"+maVoucher);
            if(!JdbcHelper.exists(c,"SELECT 1 FROM Voucher WITH(UPDLOCK,HOLDLOCK) WHERE maVoucher=?",maVoucher))throw new BusinessException("Voucher không tồn tại.");
            if(JdbcHelper.exists(c,"SELECT 1 FROM ChiTietHoaDon WHERE maVoucher=?",maVoucher))throw new BusinessException("Voucher đã dùng; hãy tạo voucher mới.");
            thayDichVu(c,maVoucher,ids);
            NhatKy.ghi(c,"GAN_VOUCHER_DICH_VU",maVoucher);return null;
        });
    }
    /** Mã các dịch vụ đang gắn với voucher, dùng để đánh dấu sẵn khi mở form. */
    public Set<String> layMaDichVu(String maVoucher) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            return new LinkedHashSet<>(JdbcHelper.query(c,
                    "SELECT maDV FROM VoucherDichVu WHERE maVoucher=? ORDER BY maDV",
                    r -> r.getString(1), maVoucher));
        });
    }

    /** Bỏ mã trùng; danh sách trống hoặc có mã null thì báo lỗi. */
    static Set<String> chuanHoa(List<String> maDichVu) {
        if (maDichVu == null || maDichVu.isEmpty() || maDichVu.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException("Phải chọn dịch vụ áp dụng.");
        }
        return new LinkedHashSet<>(maDichVu);
    }

    /**
     * Thay danh sách dịch vụ trong transaction của bên gọi; bên gọi đã kiểm tra quyền và voucher chưa dùng.
     * Dịch vụ đã ngừng chỉ được giữ lại nếu đã gắn từ trước, không gắn mới.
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

    /** Các cấu hình đã từng được gán, gồm chương trình hết hạn để quản lý sao chép tạo mới. */
    public List<Voucher> layTheoDichVu(String maDV) {
        return JdbcHelper.doc(c->{
            PhanQuyen.quyen(c,VaiTro.QUANLY,VaiTro.LETAN);
            return JdbcHelper.query(c,"SELECT v.* FROM Voucher v JOIN VoucherDichVu m ON m.maVoucher=v.maVoucher WHERE m.maDV=? ORDER BY v.ngayBatDau DESC,v.maVoucher",r->{
                Voucher v=new Voucher(r.getString("maVoucher"),r.getString("tenVoucher"),r.getBoolean("loaiGiam"),r.getBigDecimal("giaGiam"),r.getBigDecimal("giaTriGiamToiDa"),r.getObject("ngayBatDau",java.time.LocalDate.class),r.getObject("ngayKetThuc",java.time.LocalDate.class),r.getBoolean("trangThai"));
                return v;
            },maDV);
        });
    }
}
