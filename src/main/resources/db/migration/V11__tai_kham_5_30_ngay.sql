-- Tái khám: sớm nhất 5 ngày, muộn nhất 30 ngày sau phiếu khám. Chỉ đổi nếu chưa ai chỉnh tay (còn giá trị mặc định cũ).
UPDATE CauHinh SET giaTri=N'5',  ngayCapNhat=SYSDATETIME() WHERE khoa='lichhen.taiKhamMinNgay' AND giaTri=N'7';
UPDATE CauHinh SET giaTri=N'30', ngayCapNhat=SYSDATETIME() WHERE khoa='lichhen.taiKhamMaxNgay' AND giaTri=N'14';
