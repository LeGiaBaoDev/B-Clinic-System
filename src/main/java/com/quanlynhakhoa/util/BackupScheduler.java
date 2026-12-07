package com.quanlynhakhoa.util;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.quanlynhakhoa.config.AppConfig;

/**
 * Hẹn giờ sao lưu tự động theo lịch trong cấu hình.
 */
public final class BackupScheduler {

    /**
     * Việc sao lưu do tầng dữ liệu thực hiện; util không phụ thuộc dao.
     */
    public interface TacVu {

        /**
         * Sao lưu tự động bằng tài khoản được chỉ định.
         */
        String backupTuDong(String maTK) throws Exception;

        /**
         * Xóa bớt bản sao lưu tự động cũ, giữ lại số bản chỉ định.
         */
        void donAuto(int soBanGiu) throws Exception;
    }
    private static final BackupScheduler INSTANCE = new BackupScheduler();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        var t = new Thread(r, "BClinic-backup");
        t.setDaemon(true);
        return t;
    });
    private ScheduledFuture<?> task;
    private long generation;
    private volatile boolean jobDangChay;
    private final AppConfig config;
    private volatile java.util.function.Supplier<? extends TacVu> nguonTacVu;
    private final Clock clock;

    /**
     * Tạo bộ hẹn giờ mặc định (múi giờ Hồ Chí Minh).
     */
    private BackupScheduler() {
        this(new AppConfig(), null, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    /**
     * Tạo bộ hẹn giờ với cấu hình, nguồn tác vụ và đồng hồ cho trước.
     */
    public BackupScheduler(AppConfig config, java.util.function.Supplier<? extends TacVu> nguonTacVu, Clock clock) {
        this.config = config;
        this.nguonTacVu = nguonTacVu;
        this.clock = clock;
        Runtime.getRuntime().addShutdownHook(new Thread(executor::shutdown));
    }

    public static BackupScheduler getInstance() {
        return INSTANCE;
    }

    /**
     * App gắn phần thực hiện sao lưu trước khi bật lịch.
     */
    public void datTacVu(java.util.function.Supplier<? extends TacVu> nguon) {
        nguonTacVu = java.util.Objects.requireNonNull(nguon);
    }

    /**
     * Tính thời điểm chạy sao lưu kế tiếp theo lịch.
     */
    public static ZonedDateTime lanTiepTheo(ZonedDateTime now, AppConfig.LichTuDong lich) {
        ZonedDateTime next = now.toLocalDate().atTime(lich.gio()).atZone(now.getZone());
        if (lich.hangTuan()) {
            next = next.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        }
        if (!next.isAfter(now)) {
            next = next.plusDays(lich.hangTuan() ? 7 : 1);
        
        }return next;
    }

    /**
     * Đặt lại lịch theo cấu hình hiện tại.
     */
    public synchronized void khoiDongLai() {
        generation++;
        if (task != null) {
            task.cancel(false);
        }
        try {
            var lich = config.lich();
            if (lich.bat()) {
                datLich(generation, lich);
        
            }} catch (Exception e) {
            Logger.getLogger(getClass().getName()).log(Level.WARNING, "Chưa bật được lịch sao lưu", e);
        }
    }

    /**
     * Hẹn lần chạy kế tiếp, chạy xong tự hẹn lại.
     */
    private synchronized void datLich(long version, AppConfig.LichTuDong lich) {
        if (version != generation || executor.isShutdown()) {
            return;
        }
        var now = ZonedDateTime.now(clock);
        long delay = Duration.between(now, lanTiepTheo(now, lich)).toMillis();
        task = executor.schedule(() -> {
            jobDangChay = true;
            try {
                var tacVu = nguonTacVu.get();
                tacVu.backupTuDong(lich.maTK());
                tacVu.donAuto(lich.soBanGiu());
            } catch (Exception e) {
                Logger.getLogger(getClass().getName()).log(Level.WARNING, "Sao lưu tự động thất bại", e);
            } finally {
                jobDangChay = false;
                datLich(version, lich);
            }
        }, Math.max(1, delay), TimeUnit.MILLISECONDS);
    }

    /**
     * Dừng lịch sao lưu.
     */
    public synchronized void dung() {
        generation++;
        if (task != null) {
            task.cancel(false);
    
        }}

    public boolean dangChay() {
        return jobDangChay;
    }
}
