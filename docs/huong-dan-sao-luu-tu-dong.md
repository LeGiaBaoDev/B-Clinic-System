# Hướng dẫn cấu hình sao lưu tự động

> **Mục đích:** Chạy sao lưu cơ sở dữ liệu định kỳ bằng Windows Task Scheduler, không cần mở ứng dụng.

---

## Yêu cầu

- Windows 10/11 hoặc Windows Server
- Quyền Administrator (để tạo Scheduled Task)
- Ứng dụng B-Clinic đã cài đặt và cấu hình đầy đủ:
  - File `app.properties` có `backup.auto.enabled=true`
  - File `database.properties` kết nối được SQL Server
- Maven dependencies đã tải về `.m2/repository` (chạy ứng dụng ít nhất 1 lần)

---

## Bước 1: Bật lịch sao lưu tự động trong ứng dụng

1. Mở ứng dụng B-Clinic, đăng nhập với tài khoản **Quản lý**
2. Vào menu **Sao lưu & Khôi phục**
3. Chọn tab **Lịch tự động**
4. Tick ☑ **Bật sao lưu tự động khi ứng dụng mở**
5. Chọn:
   - Giờ chạy (ví dụ: `22:00`)
   - Chu kỳ: `Hằng ngày` hoặc `Hằng tuần (thứ Hai)`
   - Số bản giữ lại (ví dụ: `14` ngày)
6. Nhấn **Lưu lịch tự động**

Sau bước này, file `app.properties` sẽ có:
```properties
backup.auto.enabled=true
backup.auto.time=22:00
backup.auto.period=DAILY
backup.keep=14
backup.auto.actor=TK001
```

---

## Bước 2: Tạo Scheduled Task bằng Task Scheduler

### Cách 1: Giao diện (GUI)

1. Mở **Task Scheduler** (nhấn `Win+R`, gõ `taskschd.msc`, Enter)
2. Chọn **Create Task** (không dùng "Create Basic Task" vì thiếu tùy chọn)
3. Tab **General**:
   - Name: `BClinic Sao Luu Tu Dong`
   - Description: `Chạy sao lưu cơ sở dữ liệu B-Clinic định kỳ`
   - Security options:
     - ☑ **Run whether user is logged on or not**
     - ☑ **Run with highest privileges**
     - Configure for: `Windows 10`

4. Tab **Triggers** → **New**:
   - Begin the task: `On a schedule`
   - Settings:
     - ☑ `Daily` (hoặc `Weekly` nếu chọn hằng tuần trong app)
     - Start: `22:00:00` (giờ trong `app.properties`)
     - Recur every: `1` days
   - Advanced settings:
     - ☑ Enabled
   - OK

5. Tab **Actions** → **New**:
   - Action: `Start a program`
   - Program/script: `powershell.exe`
   - Add arguments:
     ```
     -NoProfile -ExecutionPolicy Bypass -File "D:\duong\dan\den\B-Clinic-System\scripts\chay_sao_luu_tu_dong.ps1"
     ```
     (Thay `D:\duong\dan\den\` bằng đường dẫn thật tới thư mục B-Clinic-System)
   - Start in: để trống
   - OK

6. Tab **Conditions**:
   - ☐ Bỏ tick **Start the task only if the computer is on AC power** (nếu muốn chạy cả khi dùng pin laptop)

7. Tab **Settings**:
   - ☑ **Allow task to be run on demand**
   - ☑ **Run task as soon as possible after a scheduled start is missed**
   - ☐ Bỏ tick **Stop the task if it runs longer than** (sao lưu DB lớn có thể lâu)

8. Nhấn **OK** → nhập mật khẩu Windows của bạn khi hỏi

---

### Cách 2: PowerShell (tạo tự động)

Mở PowerShell **với quyền Administrator**, chạy lệnh sau (thay `D:\duong\dan\` bằng đường dẫn thật):

```powershell
$action = New-ScheduledTaskAction -Execute "powershell.exe" `
    -Argument '-NoProfile -ExecutionPolicy Bypass -File "D:\duong\dan\den\B-Clinic-System\scripts\chay_sao_luu_tu_dong.ps1"'

$trigger = New-ScheduledTaskTrigger -Daily -At "22:00"

$principal = New-ScheduledTaskPrincipal -UserId "$env:USERDOMAIN\$env:USERNAME" `
    -LogonType S4U -RunLevel Highest

$settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries -StartWhenAvailable

Register-ScheduledTask -TaskName "BClinic Sao Luu Tu Dong" `
    -Action $action -Trigger $trigger -Principal $principal `
    -Settings $settings -Description "Sao lưu tự động cơ sở dữ liệu B-Clinic"
```

---

## Bước 3: Kiểm tra thử

1. Trong Task Scheduler, chuột phải task `BClinic Sao Luu Tu Dong` → **Run**
2. Xem kết quả:
   - Tab **History** (nếu không thấy, vào menu **View** → **Enable All Tasks History**)
   - Hoặc kiểm tra thư mục sao lưu (đường dẫn trong `app.properties`, mặc định `backups/`)
   - File `backup-history.csv` có dòng mới với `Loai=TU_DONG`, `KetQua=THANH_CONG`

3. Nếu lỗi:
   - Mở PowerShell, chạy thủ công:
     ```powershell
     cd "D:\duong\dan\den\B-Clinic-System"
     .\scripts\chay_sao_luu_tu_dong.ps1
     ```
   - Xem thông báo lỗi:
     - `Chưa bật lịch tự động trong ứng dụng` → quay bước 1
     - `Không kết nối được SQL Server` → kiểm tra `database.properties`, SQL Server có chạy không
     - `java: command not found` → thêm JDK vào PATH
     - Maven JAR không tìm thấy → chạy `mvn compile` trong thư mục B-Clinic-System

---

## Lưu ý

- **Giờ chạy khác giờ làm việc:** Nên đặt giờ sao lưu khi ít người dùng (22:00–06:00) để không ảnh hưởng hiệu suất.
- **Quyền SQL Server:** Tài khoản trong `database.properties` cần quyền `BACKUP DATABASE`.
- **Dung lượng ổ đĩa:** Sao lưu hằng ngày tốn ~10MB–1GB/bản tùy dữ liệu; kiểm tra ổ đĩa định kỳ.
- **Số bản giữ lại:** Ứng dụng tự xóa bản cũ theo `backup.keep` (ví dụ 14 ngày), nhưng bản thủ công không bị xóa.
- **Khôi phục:** Dùng màn hình **Sao lưu & Khôi phục** trong ứng dụng, không restore trực tiếp SQL Server (ứng dụng cần đóng toàn bộ kết nối).

---

## Tham khảo

- [Task Scheduler — Microsoft Docs](https://learn.microsoft.com/en-us/windows/win32/taskschd/task-scheduler-start-page)
- [SQL Server BACKUP — Microsoft Docs](https://learn.microsoft.com/en-us/sql/t-sql/statements/backup-transact-sql)
- Code: `src/main/java/com/quanlynhakhoa/SaoLuuTuDong.java`, `scripts/chay_sao_luu_tu_dong.ps1`
