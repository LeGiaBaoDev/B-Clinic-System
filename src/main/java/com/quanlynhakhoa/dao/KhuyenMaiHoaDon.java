package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.entity.Voucher;
import java.math.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Chọn mã tốt nhất theo từng dịch vụ; mỗi mã chỉ giảm một lần trên cả hóa đơn, tính trên tổng tiền hàng
 * chưa thuế của các dịch vụ gắn mã rồi phân bổ xuống dòng bằng lũy kế.
 */
final class KhuyenMaiHoaDon {
    private record Dong(int id,String maDV,BigDecimal hang,BigDecimal thueSuat,int phienBan) { }
    private record UngVien(String maDV,Voucher voucher) { }
    private KhuyenMaiHoaDon() { }
    static void apDung(Connection c,String maHD,String maNhap) throws SQLException {
        BigDecimal daThu=JdbcHelper.one(c,"SELECT tongDaThu FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHD=?",r->r.getBigDecimal(1),maHD);
        if(daThu==null) throw new com.quanlynhakhoa.exception.BusinessException("Hóa đơn không tồn tại.");
        if(daThu.signum()>0) {
            if(maNhap!=null) throw new com.quanlynhakhoa.exception.BusinessException("Khuyến mãi đã chốt sau lần thu đầu tiên.");
            return;
        }
        List<Dong> rows=JdbcHelper.query(c,"SELECT maCTHD,maDV,tienHang,thueSuatGTGT,phienBanCongThuc FROM ChiTietHoaDon WHERE maHD=? ORDER BY maCTHD",
                r->new Dong(r.getInt(1),r.getString(2),r.getBigDecimal(3),r.getBigDecimal(4),r.getInt(5)),maHD);
        Map<String,BigDecimal> totals=new LinkedHashMap<>();
        for(Dong row:rows) totals.merge(row.maDV(),row.hang(),BigDecimal::add);
        LocalDate day=LocalDate.now();
        List<UngVien> candidates=JdbcHelper.query(c,"""
                SELECT m.maDV,v.* FROM VoucherDichVu m JOIN Voucher v ON v.maVoucher=m.maVoucher
                WHERE v.trangThai=1 AND v.ngayBatDau<=? AND v.ngayKetThuc>=?
                  AND EXISTS(SELECT 1 FROM ChiTietHoaDon d WHERE d.maHD=? AND d.maDV=m.maDV)
                ORDER BY v.maVoucher
                """,r->{
            Voucher v=new Voucher(r.getString("maVoucher"),r.getString("tenVoucher"),r.getBoolean("loaiGiam"),
                r.getBigDecimal("giaGiam"),r.getBigDecimal("giaTriGiamToiDa"),r.getObject("ngayBatDau",LocalDate.class),r.getObject("ngayKetThuc",LocalDate.class),true);
            return new UngVien(r.getString("maDV"),v);
        },day,day,maHD);
        if(maNhap!=null && candidates.stream().noneMatch(v->v.voucher().getMaVoucher().equals(maNhap)))
            throw new com.quanlynhakhoa.exception.BusinessException("Voucher không phù hợp với dịch vụ hoặc đã hết hiệu lực.");
        Map<String,Voucher> chon=new HashMap<>();
        if(maNhap!=null){
            // Khách đã chọn mã: chỉ áp đúng mã đó cho các dịch vụ được cấu hình.
            for(UngVien v:candidates) if(v.voucher().getMaVoucher().equals(maNhap)) chon.put(v.maDV(),v.voucher());
        }else{
            // Tự chọn mã giảm nhiều nhất cho từng dịch vụ.
            Map<String,BigDecimal> best=new HashMap<>();
            for(UngVien v:candidates){
                BigDecimal amount=VoucherDAO.tinhTienGiam(v.voucher(),totals.get(v.maDV()));
                if(amount.compareTo(best.getOrDefault(v.maDV(),BigDecimal.ZERO))>0){chon.put(v.maDV(),v.voucher());best.put(v.maDV(),amount);}
            }
        }
        Map<String,Voucher> voucherTheoMa=new HashMap<>();
        Map<String,BigDecimal> tongTheoMa=new LinkedHashMap<>();
        for(Dong row:rows){
            Voucher v=chon.get(row.maDV());
            if(v==null) continue;
            voucherTheoMa.put(v.getMaVoucher(),v);
            tongTheoMa.merge(v.getMaVoucher(),row.hang(),BigDecimal::add);
        }
        // Mỗi mã tính giảm đúng một lần trên tổng tiền hàng chưa thuế của các dòng gắn mã.
        Map<String,BigDecimal> giamTheoMa=new HashMap<>();
        for(var e:tongTheoMa.entrySet())
            giamTheoMa.put(e.getKey(),VoucherDAO.tinhTienGiam(voucherTheoMa.get(e.getKey()),e.getValue()));
        Map<String,BigDecimal> luyKe=new HashMap<>();
        for(Dong row:rows){
            Voucher v=chon.get(row.maDV());
            BigDecimal giam=BigDecimal.ZERO;
            if(v!=null){
                String ma=v.getMaVoucher();
                BigDecimal full=giamTheoMa.get(ma),tong=tongTheoMa.get(ma);
                BigDecimal before=luyKe.getOrDefault(ma,BigDecimal.ZERO),after=before.add(row.hang());
                giam=full.multiply(after).divide(tong,2,RoundingMode.HALF_UP)
                    .subtract(full.multiply(before).divide(tong,2,RoundingMode.HALF_UP))
                    .min(row.hang());
                luyKe.put(ma,after);
            }
            BigDecimal thue=row.thueSuat()==null?BigDecimal.ZERO.setScale(2)
                        :row.phienBan()==1?ChiTietPhieuKhamDAO.tinhTienThue(row.hang(),row.thueSuat())
                        :ChiTietPhieuKhamDAO.tinhTienThue(row.hang().subtract(giam),row.thueSuat());
            BigDecimal thanhTien=row.hang().subtract(giam).add(thue);
            JdbcHelper.update(c,"""
                    UPDATE ChiTietHoaDon SET maVoucher=?,tenKhuyenMai=?,loaiGiam=?,giaTriGiam=?,
                        tienGiam=?,tienGTGT=?,thanhTien=? WHERE maCTHD=?
                    """,v==null?null:v.getMaVoucher(),v==null?null:v.getTenVoucher(),v==null?null:v.isLoaiGiam(),
                    v==null?null:v.getGiaGiam(),giam,thue,thanhTien,row.id());
        }
    }
}
