package com.quanlynhakhoa.dao;

import java.time.LocalDate;
import java.util.List;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Thống kê lịch hẹn theo ngày và trạng thái.
 */
public class ThongKeLichHenDAO {

    /**
     * Số lịch hẹn của một ngày theo trạng thái.
     */
    public record TheoNgay(LocalDate ngay, long tong, long daDat, long daDen,
            long hoanTat, long daHuy) {

    }

    /**
     * Tổng hợp lịch hẹn trong khoảng ngày, tỷ lệ tính theo phần trăm.
     */
    public record TongHop(long tong, long daDat, long daDen, long hoanTat, long daHuy) {

        /**
         * Kiểm tra có lịch hẹn nào.
         */
        public boolean coDuLieu() {
            return tong > 0;
        }

        /**
         * Tính tỷ lệ lịch đã đặt.
         */
        public double tyLeDaDat() {
            return tyLe(daDat);
        }

        /**
         * Tính tỷ lệ lịch đã đến.
         */
        public double tyLeDaDen() {
            return tyLe(daDen);
        }

        /**
         * Tính tỷ lệ lịch hoàn tất.
         */
        public double tyLeHoanTat() {
            return tyLe(hoanTat);
        }

        /**
         * Tính tỷ lệ lịch đã hủy.
         */
        public double tyLeDaHuy() {
            return tyLe(daHuy);
        }

        /**
         * Tính tỷ lệ chuyển đổi, bằng lịch hoàn tất chia tổng lịch.
         */
        public double tyLeChuyenDoi() {
            return tyLeHoanTat();
        }

        /**
         * Tính phần trăm của một số lượng trên tổng.
         */
        private double tyLe(long soLuong) {
            return tong == 0 ? 0 : 100.0 * soLuong / tong;
        }

        /**
         * Cộng các ngày thành một tổng hợp.
         */
        static TongHop cong(List<TheoNgay> ds) {
            long tong = 0;
            long daDat = 0;
            long daDen = 0;
            long hoanTat = 0;
            long daHuy = 0;
            for (TheoNgay n : ds) {
                tong += n.tong();
                daDat += n.daDat();
                daDen += n.daDen();
                hoanTat += n.hoanTat();
                daHuy += n.daHuy();
            }
            return new TongHop(tong, daDat, daDen, hoanTat, daHuy);
        }
    }

    /**
     * Tổng hợp lịch hẹn theo khoảng ngày, có thể lọc theo nha sĩ.
     */
    public TongHop tongHop(LocalDate tu, LocalDate den, String maNhaSi) {
        return TongHop.cong(thongKe(tu, den, maNhaSi));
    }

    /**
     * Tổng hợp lịch hẹn của một ngày.
     */
    public TongHop theoNgay(LocalDate ngay) {
        yeuCau(ngay != null, "Khoảng ngày không hợp lệ.");
        return tongHop(ngay, ngay, null);
    }

    /**
     * Thống kê lịch hẹn theo từng ngày.
     */
    public List<TheoNgay> thongKe(LocalDate tu, LocalDate den, String maNhaSi) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            yeuCau(actor.vaiTro() != VaiTro.LETAN || tu.equals(den),
                    "Lễ tân chỉ được xem thống kê theo từng ngày.");
            String ns = maNhaSi;
            if (actor.vaiTro() == VaiTro.NHASI) {
                yeuCau(ns == null || ns.equals(actor.maNV()),
                        "Chỉ được thống kê lịch của mình.");
                ns = actor.maNV();
            }
            return JdbcHelper.query(c, "SELECT CAST(ngayGioHen AS DATE),COUNT_BIG(*),"
                    + "SUM(CASE WHEN trangThai='DA_DAT' THEN CAST(1 AS BIGINT) ELSE 0 END),"
                    + "SUM(CASE WHEN trangThai='DA_DEN' THEN CAST(1 AS BIGINT) ELSE 0 END),"
                    + "SUM(CASE WHEN trangThai='HOAN_TAT' THEN CAST(1 AS BIGINT) ELSE 0 END),"
                    + "SUM(CASE WHEN trangThai='DA_HUY' THEN CAST(1 AS BIGINT) ELSE 0 END)"
                    + " FROM LichHen WHERE ngayGioHen>=? AND ngayGioHen<?"
                    + " AND (? IS NULL OR maNV=?)"
                    + " GROUP BY CAST(ngayGioHen AS DATE)"
                    + " ORDER BY CAST(ngayGioHen AS DATE)",
                    r -> new TheoNgay(r.getObject(1, LocalDate.class), r.getLong(2),
                            r.getLong(3), r.getLong(4), r.getLong(5), r.getLong(6)),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), ns, ns);
        });
    }

    /**
     * Kiểm tra khoảng ngày hợp lệ.
     */
    private static void khoangNgay(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null && !den.isBefore(tu), "Khoảng ngày không hợp lệ.");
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
