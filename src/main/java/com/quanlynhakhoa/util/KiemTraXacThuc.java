package com.quanlynhakhoa.util;

/**
 * Kiểm tra dữ liệu đăng nhập, đổi và đặt lại mật khẩu.
 */
public final class KiemTraXacThuc {

    public static final int DO_DAI_MAT_KHAU_TOI_THIEU = 6;

    private KiemTraXacThuc() {
    }

    /**
     * Kiểm tra mật khẩu mới khi đổi lần đầu; trả câu lỗi hoặc null.
     */
    public static String loiDoiMatKhauLanDau(String matKhauMoi, String nhapLai) {
        if (matKhauMoi == null || matKhauMoi.isBlank() || matKhauMoi.length() < DO_DAI_MAT_KHAU_TOI_THIEU) {
            return "Mật khẩu mới phải có ít nhất " + DO_DAI_MAT_KHAU_TOI_THIEU + " ký tự, không chỉ gồm khoảng trắng.";
        }
        if (QuyTacTaiKhoan.MAT_KHAU_MAC_DINH.equals(matKhauMoi)) {
            return "Mật khẩu mới phải khác mật khẩu mặc định.";
        }
        if (!matKhauMoi.equals(nhapLai)) {
            return "Xác nhận mật khẩu không khớp.";
        }
        return null;
    }

    /**
     * Kiểm tra dữ liệu đăng nhập; trả câu lỗi hoặc null.
     */
    public static String loiDangNhap(String tenDangNhap, String matKhau) {
        if (tenDangNhap == null || tenDangNhap.isBlank()) {
            return "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.";
        }
        if (matKhau == null || matKhau.isBlank()) {
            return "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.";
        }
        return null;
    }

    /**
     * Kiểm tra dữ liệu đặt lại mật khẩu; trả câu lỗi hoặc null.
     */
    public static String loiDatLaiMatKhau(String lienHe, String matKhauMoi, String nhapLai) {
        if (lienHe == null || lienHe.isBlank()) {
            return "Vui lòng nhập số điện thoại hoặc email.";
        }
        if (!laLienHeHopLe(lienHe)) {
            return "Số điện thoại hoặc email không đúng định dạng.";
        }
        if (matKhauMoi == null || matKhauMoi.length() < DO_DAI_MAT_KHAU_TOI_THIEU) {
            return "Mật khẩu phải có ít nhất " + DO_DAI_MAT_KHAU_TOI_THIEU + " ký tự.";
        }
        if (!matKhauMoi.equals(nhapLai)) {
            return "Mật khẩu xác nhập không khớp.";
        }
        return null;
    }

    /**
     * Kiểm tra số điện thoại hoặc email hợp lệ.
     */
    public static boolean laLienHeHopLe(String lienHe) {
        if (lienHe == null) {
            return false;
        }
        String id = lienHe.trim();
        return id.matches(DinhDang.SDT_NHAN_VIEN) || id.matches(DinhDang.EMAIL);
    }
}
