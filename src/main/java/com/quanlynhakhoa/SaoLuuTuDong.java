package com.quanlynhakhoa;

import com.quanlynhakhoa.config.AppConfig;
import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.dao.BackupDAO;

/**
 * Chạy một lần sao lưu tự động khi ứng dụng không mở
 * (scripts/chay_sao_luu_tu_dong.ps1).
 */
public final class SaoLuuTuDong {

    private SaoLuuTuDong() {
    }

    /**
     * Chạy sao lưu tự động một lần rồi dọn bản cũ.
     */
    public static void main(String[] args) throws Exception {
        var lich = new AppConfig().lich();
        if (!lich.bat()) {
            throw new IllegalStateException("Chưa bật lịch tự động trong ứng dụng.");
        }
        try {
            var dao = new BackupDAO();
            System.out.println(dao.backupTuDong(lich.maTK()));
            dao.donAuto(lich.soBanGiu());
        } finally {
            DatabaseConnection.getInstance().getDataSource().close();
        }
    }
}
