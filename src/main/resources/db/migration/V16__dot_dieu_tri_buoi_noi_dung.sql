-- V16: mỗi buổi của đợt điều trị ghi răng và nội dung dự kiến (đợt tạo tự động từ màn Khám). Không sửa V1–V15.
ALTER TABLE DotDieuTri_Buoi ADD rangDuKien NVARCHAR(100) NULL;
ALTER TABLE DotDieuTri_Buoi ADD noiDung NVARCHAR(500) NULL;
