package com.quanlynhakhoa.exception;

/**
 * Ném khi có lỗi truy cập cơ sở dữ liệu (bọc SQLException). DAO ném, UI bắt và
 * hiển thị thông báo tiếng Việt cho người dùng.
 */
public class DataAccessException extends RuntimeException {

    /**
     * Tạo lỗi truy cập dữ liệu với thông báo.
     */
    public DataAccessException(String message) {
        super(message);
    }

    /**
     * Tạo lỗi truy cập dữ liệu kèm nguyên nhân.
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
