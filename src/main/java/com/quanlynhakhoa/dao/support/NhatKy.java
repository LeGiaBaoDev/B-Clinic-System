package com.quanlynhakhoa.dao.support;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.util.SessionManager;

/**
 * Ghi nhật ký hệ thống; mật khẩu và nội dung nhạy cảm không được ghi vào đây.
 */
public final class NhatKy {

    private NhatKy() {
    }

    /**
     * Ghi nhật ký theo người đang đăng nhập; bỏ qua nếu chưa có phiên.
     */
    public static void ghi(Connection c, String hanhDong, String noiDung) throws SQLException {
        TaiKhoan actor = SessionManager.getInstance().getCurrentUser();
        if (actor != null) {
            ghi(c, actor.getMaTK(), hanhDong, noiDung);
        }
    }

    /**
     * Ghi nhật ký cho tài khoản chỉ định, dùng khi chưa có phiên.
     */
    public static void ghi(Connection c, String maTK, String hanhDong, String noiDung)
            throws SQLException {
        if (maTK == null) {
            return;
        }
        JdbcHelper.update(c, "INSERT INTO NhatKyHeThong(maNhatKy,maTK,thoiDiem,hanhDong,noiDungThayDoi)"
                + " VALUES(?,?,?,?,?)",
                MaSinh.maMoi(c, MaSinh.Bang.NHAT_KY, null),
                maTK, LocalDateTime.now(), hanhDong, noiDung);
    }
}
