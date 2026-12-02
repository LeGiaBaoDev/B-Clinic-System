package com.quanlynhakhoa.ui.component;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;

/**
 * Panel nền trắng bo góc có viền.
 */
public class SurfacePanel extends JPanel {

    private final int radius;

    /**
     * Tạo panel bo góc mặc định.
     */
    public SurfacePanel(LayoutManager layout) {
        this(layout, 8);
    }

    /**
     * Tạo panel với độ bo góc chỉ định.
     */
    public SurfacePanel(LayoutManager layout, int radius) {
        super(layout);
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiConstants.SURFACE);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        g.setColor(UiConstants.BORDER);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        g.dispose();
        super.paintComponent(graphics);
    }
}
