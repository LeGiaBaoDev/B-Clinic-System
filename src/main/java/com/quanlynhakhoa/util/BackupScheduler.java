package com.quanlynhakhoa.util;

import com.quanlynhakhoa.config.AppConfig;
import java.time.*;
import java.util.concurrent.*;
import java.util.logging.*;

/** Lịch chạy khi ứng dụng mở. Tác vụ được quản lý đã cấu hình cấp quyền, kiểm lại mỗi lần. */
public final class BackupScheduler {
    /** Việc sao lưu do tầng dữ liệu thực hiện; util không phụ thuộc dao. */
    public interface TacVu {
        String backupTuDong(String maTK) throws Exception;
        void donAuto(int soBanGiu) throws Exception;
    }
    private static final BackupScheduler INSTANCE=new BackupScheduler();
    private final ScheduledExecutorService executor=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"BClinic-backup");t.setDaemon(true);return t;});
    private ScheduledFuture<?> task;
    private long generation;
    private volatile boolean jobDangChay;
    private final AppConfig config;
    private volatile java.util.function.Supplier<? extends TacVu> nguonTacVu;
    private final Clock clock;
    private BackupScheduler(){this(new AppConfig(),null,Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));}
    public BackupScheduler(AppConfig config,java.util.function.Supplier<? extends TacVu> nguonTacVu,Clock clock){this.config=config;this.nguonTacVu=nguonTacVu;this.clock=clock;Runtime.getRuntime().addShutdownHook(new Thread(executor::shutdown));}
    public static BackupScheduler getInstance(){return INSTANCE;}
    /** App gắn phần thực hiện sao lưu trước khi bật lịch. */
    public void datTacVu(java.util.function.Supplier<? extends TacVu> nguon){nguonTacVu=java.util.Objects.requireNonNull(nguon);}
    public static ZonedDateTime lanTiepTheo(ZonedDateTime now,AppConfig.LichTuDong lich){
        ZonedDateTime next=now.toLocalDate().atTime(lich.gio()).atZone(now.getZone());
        if(lich.hangTuan())next=next.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        if(!next.isAfter(now))next=next.plusDays(lich.hangTuan()?7:1);return next;
    }
    public synchronized void khoiDongLai(){
        generation++;if(task!=null)task.cancel(false);
        try{var lich=config.lich();if(lich.bat())datLich(generation,lich);}
        catch(Exception e){Logger.getLogger(getClass().getName()).log(Level.WARNING,"Chưa bật được lịch sao lưu",e);}
    }
    private synchronized void datLich(long version,AppConfig.LichTuDong lich){
        if(version!=generation||executor.isShutdown())return;
        var now=ZonedDateTime.now(clock);long delay=Duration.between(now,lanTiepTheo(now,lich)).toMillis();
        task=executor.schedule(()->{jobDangChay=true;try{var tacVu=nguonTacVu.get();tacVu.backupTuDong(lich.maTK());tacVu.donAuto(lich.soBanGiu());}
            catch(Exception e){Logger.getLogger(getClass().getName()).log(Level.WARNING,"Sao lưu tự động thất bại",e);}
            finally{jobDangChay=false;datLich(version,lich);}},Math.max(1,delay),TimeUnit.MILLISECONDS);
    }
    public synchronized void dung(){generation++;if(task!=null)task.cancel(false);}
    public boolean dangChay(){return jobDangChay;}
}
