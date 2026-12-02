package com.quanlynhakhoa.util;

import com.quanlynhakhoa.entity.TaiKhoan;

/**
 * Giữ tài khoản đang đăng nhập của ứng dụng.
 */
public class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private TaiKhoan currentUser;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    /**
     * Lưu tài khoản sau khi đăng nhập thành công.
     */
    public void login(TaiKhoan taiKhoan) {
        if (taiKhoan == null) {
            throw new IllegalArgumentException("Tài khoản không được null");
        }
        this.currentUser = taiKhoan;
    }

    /**
     * Xóa phiên đăng nhập hiện tại.
     */
    public void logout() {
        this.currentUser = null;
    }

    /**
     * Lấy tài khoản đang đăng nhập; null nếu chưa đăng nhập.
     */
    public TaiKhoan getCurrentUser() {
        return currentUser;
    }

    /**
     * Kiểm tra đã có tài khoản đăng nhập chưa.
     */
    public boolean isLoggedIn() {
        return currentUser != null;
    }
}
