package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Component;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.ui.component.LineIcon;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

/**
 * Hộp thoại Trợ giúp & hướng dẫn dùng chung cho cả 3 vai trò; chỉ khác nội
 * dung.
 */
public final class DlgTroGiup {

    private DlgTroGiup() {
    }

    /**
     * Mở hộp thoại trợ giúp theo vai trò.
     */
    public static void hien(Component cha, VaiTro vaiTro) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(SURFACE);
        p.setBorder(new EmptyBorder(4, 4, 4, 10));
        JLabel tieuDe = new JLabel("Mẹo sử dụng nhanh");
        tieuDe.setFont(bold(14));
        tieuDe.setForeground(TEXT);
        tieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(tieuDe);
        p.add(Box.createVerticalStrut(10));
        for (String dong : noiDung(vaiTro)) {
            p.add(dong(dong));
        }
        JOptionPane.showMessageDialog(cha, p, "Hướng dẫn sử dụng", JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Lấy các đoạn hướng dẫn theo vai trò.
     */
    private static String[] noiDung(VaiTro vaiTro) {
        String[] chung = {
            "Nhấn F5 để tải lại dữ liệu mới nhất từ máy chủ.",
            "Chuông thông báo hiện số lượng việc đang chờ; nhấn để xem chi tiết.",
            "Dùng nút Đăng xuất ở cuối thanh bên khi rời máy."};
        String[] rieng = switch (vaiTro) {
            case LETAN ->
                new String[]{
                    "Tra cứu, thêm và cập nhật khách hàng tại màn hình Khách hàng.",
                    "Đặt, đổi hoặc hủy lịch hẹn tại màn hình Lịch hẹn; tiếp nhận khách khi họ đến."};
            case NHASI ->
                new String[]{
                    "Chọn một ngày trên thanh tuần để xem lịch hẹn của ngày đó.",
                    "Chọn một lịch hẹn rồi bấm “Xem bệnh án” để mở hồ sơ bệnh nhân."};
            case QUANLY ->
                new String[]{
                    "Màn Tổng quan tự làm mới mỗi phút và cho biết lịch hẹn, doanh thu trong ngày.",
                    "Duyệt đơn nghỉ phép tại Lịch làm việc; sao lưu dữ liệu tại mục Sao lưu."};
        };
        String[] all = new String[rieng.length + chung.length];
        System.arraycopy(rieng, 0, all, 0, rieng.length);
        System.arraycopy(chung, 0, all, rieng.length, chung.length);
        return all;
    }

    /**
     * Dựng một dòng nội dung hướng dẫn.
     */
    private static JPanel dong(String noiDung) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel cham = new JLabel(new LineIcon(LineIcon.Type.CHECK, TEAL, 15));
        cham.setVerticalAlignment(SwingConstants.TOP);
        row.add(cham, BorderLayout.WEST);
        JLabel txt = new JLabel("<html><div style='width:300px'>" + noiDung + "</div></html>");
        txt.setFont(font(12));
        txt.setForeground(TEXT);
        row.add(txt, BorderLayout.CENTER);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrap.setBorder(new EmptyBorder(0, 0, 8, 0));
        wrap.add(row, BorderLayout.CENTER);
        return wrap;
    }
}
