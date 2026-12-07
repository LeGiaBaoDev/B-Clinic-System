package com.quanlynhakhoa.ui.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.RootPaneContainer;

import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;

/**
 * Biến một JDialog thành thanh trượt bên phải, nền cửa sổ chủ được làm mờ khi
 * mở.
 */
public final class ThanhBen {

    /**
     * Chặn tạo đối tượng vì chỉ có hàm tĩnh.
     */
    private ThanhBen() {
    }

    /**
     * Biến dialog thành thanh bên phải; gọi trong constructor trước khi hiển
     * thị.
     */
    public static void gan(JDialog dlg, Window owner, int rong) {
        dlg.setUndecorated(true);
        dlg.getRootPane().setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER));
        Rectangle vung = owner != null ? owner.getBounds()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dlg.setBounds(vung.x + vung.width - rong, vung.y, rong, vung.height);
        if (owner instanceof RootPaneContainer chu) {
            Component cu = chu.getGlassPane();
            dlg.addWindowListener(new WindowAdapter() {
                @Override
                public void windowOpened(WindowEvent e) {
                    chu.setGlassPane(new Mo());
                    chu.getGlassPane().setVisible(true);
                }

                @Override
                public void windowClosed(WindowEvent e) {
                    chu.setGlassPane(cu);
                }
            });
        }
    }

    /**
     * Lịch chọn ngày tiếng Việt, bỏ cột số tuần, có nút "Hôm nay".
     */
    public static void kieuLich(com.toedter.calendar.JDateChooser dp) {
        dp.setLocale(java.util.Locale.of("vi", "VN"));
        com.toedter.calendar.JCalendar jc = dp.getJCalendar();
        jc.setLocale(java.util.Locale.of("vi", "VN"));
        jc.setPreferredSize(new java.awt.Dimension(340, 290));
        jc.setFont(UiConstants.font(13));
        jc.setWeekOfYearVisible(false);
        jc.setDecorationBackgroundVisible(false);
        jc.setDecorationBordersVisible(false);
        jc.setTodayButtonVisible(true);
        jc.setTodayButtonText("Hôm nay");
        jc.setNullDateButtonVisible(false);
        jc.getDayChooser().setFont(UiConstants.font(13));
        jc.getDayChooser().setWeekOfYearVisible(false);
        jc.getDayChooser().setDecorationBackgroundColor(new Color(0xE7F4F3));
        jc.getDayChooser().setSundayForeground(new Color(0xC0392B));
        jc.getMonthChooser().setFont(UiConstants.bold(14));
        jc.getYearChooser().setFont(UiConstants.bold(14));
        // đặt locale làm đổi dạng hiển thị, trả về dd/MM/yyyy
        dp.setDateFormatString("dd/MM/yyyy");
    }

    /**
     * Vùng cuộn dọc bọc nội dung, luôn rộng đúng bằng khung nhìn (không tràn
     * ngang).
     */
    public static javax.swing.JScrollPane cuon(JPanel noiDung) {
        JPanel theoRong = new JPanel(new java.awt.BorderLayout()) {
            @Override
            public java.awt.Dimension getPreferredSize() {
                java.awt.Dimension d = super.getPreferredSize();
                java.awt.Container cha = getParent();
                return new java.awt.Dimension(cha == null ? d.width : cha.getWidth(), d.height);
            }
        };
        theoRong.setOpaque(false);
        theoRong.add(noiDung, java.awt.BorderLayout.NORTH);
        javax.swing.JScrollPane sp = new javax.swing.JScrollPane(theoRong,
                javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /**
     * Lớp phủ mờ che cửa sổ chủ.
     */
    private static final class Mo extends JPanel {

        /**
         * Tạo lớp phủ chặn thao tác chuột.
         */
        Mo() {
            setOpaque(false);
            addMouseListener(new MouseAdapter() {
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(20, 30, 40, 90));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
