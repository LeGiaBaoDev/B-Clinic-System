package com.quanlynhakhoa.util;

import com.quanlynhakhoa.dao.LichHenDAO;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/** Bộ hẹn giờ chạy ngầm khi màn lễ tân hoặc quản lý đang mở: hủy lịch quá giờ hẹn mà bệnh nhân chưa đến. */
public final class TuHuyLichQuaGio {

    private static final Logger LOG = Logger.getLogger(TuHuyLichQuaGio.class.getName());

    private TuHuyLichQuaGio() {
    }

    /** Tạo (chưa chạy) bộ hẹn giờ; gọi start() khi màn hiện, stop() khi màn bị gỡ. Chạy ngay lần đầu rồi mỗi 5 phút. */
    public static Timer tao() {
        Timer t = new Timer(5 * 60_000, e -> new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                new LichHenDAO().huyLichQuaGio();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "Không tự hủy được lịch quá giờ", ex);
                }
            }
        }.execute());
        t.setInitialDelay(0);
        return t;
    }
}
