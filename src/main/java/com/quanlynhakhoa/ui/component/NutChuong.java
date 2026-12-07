package com.quanlynhakhoa.ui.component;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;

/**
 * Nút chuông thông báo: chỉ vẽ badge đỏ kèm số khi có thông báo thật.
 */
public final class NutChuong extends JButton {

    private int soLuong;

    /**
     * Tạo nút chuông không viền.
     */
    public NutChuong() {
        super(new LineIcon(LineIcon.Type.BELL, UiConstants.MUTED, 23));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(36, 38));
    }

    /**
     * Đặt số thông báo hiện trên chuông.
     */
    public void setSoLuong(int n) {
        n = Math.max(0, n);
        if (n != soLuong) {
            soLuong = n;
            setToolTipText(n == 0 ? "Không có thông báo mới" : n + " thông báo");
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (soLuong == 0) {
            return;
        }
        String s = soLuong > 99 ? "99+" : String.valueOf(soLuong);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(UiConstants.bold(9));
        FontMetrics fm = g2.getFontMetrics();
        int w = Math.max(14, fm.stringWidth(s) + 8);
        int x = getWidth() - w - 1;
        g2.setColor(new Color(0xD93A3A));
        g2.fillRoundRect(x, 2, w, 14, 14, 14);
        g2.setColor(Color.WHITE);
        g2.drawString(s, x + (w - fm.stringWidth(s)) / 2, 2 + (14 + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
