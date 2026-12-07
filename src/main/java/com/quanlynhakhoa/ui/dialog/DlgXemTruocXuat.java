package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

/**
 * Bảng xem trước dữ liệu sắp xuất; người dùng xác nhận rồi mới chọn nơi lưu
 * file.
 */
public final class DlgXemTruocXuat extends JDialog {

    private boolean dongY;

    /**
     * Tạo hộp thoại xem trước dữ liệu xuất.
     */
    private DlgXemTruocXuat(Window owner, String tieuDe, String[] cot, List<Object[]> dong) {
        super(owner, tieuDe, ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(BACKGROUND);
        root.setBorder(new EmptyBorder(18, 22, 16, 22));

        JLabel lblTieuDe = new JLabel("Xem trước · " + dong.size() + " dòng");
        lblTieuDe.setFont(bold(18));
        lblTieuDe.setForeground(TEXT);
        JLabel lblPhu = new JLabel("Kiểm tra dữ liệu rồi bấm \"Lưu\" để xuất file Excel.");
        lblPhu.setFont(font(12));
        lblPhu.setForeground(MUTED);
        JPanel dau = new JPanel(new BorderLayout(0, 4));
        dau.setOpaque(false);
        dau.add(lblTieuDe, BorderLayout.NORTH);
        dau.add(lblPhu, BorderLayout.CENTER);
        root.add(dau, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(cot, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        dong.forEach(model::addRow);
        JTable bang = new JTable(model);
        bang.setRowHeight(28);
        bang.setFont(font(12));
        bang.setShowVerticalLines(false);
        bang.setGridColor(new Color(0xEDF1F5));
        bang.getTableHeader().setFont(bold(11));
        bang.getTableHeader().setForeground(MUTED);
        bang.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        JScrollPane cuon = new JScrollPane(bang);
        cuon.setBorder(BorderFactory.createLineBorder(BORDER));
        cuon.getViewport().setBackground(Color.WHITE);
        root.add(cuon, BorderLayout.CENTER);

        JButton btnHuy = new JButton("Hủy");
        btnHuy.setPreferredSize(new Dimension(86, 36));
        btnHuy.addActionListener(e -> dispose());
        JButton btnXuat = new JButton("Lưu");
        btnXuat.setBackground(TEAL);
        btnXuat.setForeground(Color.WHITE);
        btnXuat.setFont(bold(13));
        btnXuat.setPreferredSize(new Dimension(150, 36));
        btnXuat.addActionListener(e -> {
            dongY = true;
            dispose();
        });
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        nut.add(btnHuy);
        nut.add(btnXuat);
        root.add(nut, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnXuat);
        setSize(980, 560);
        setLocationRelativeTo(owner);
    }

    /**
     * Hiện bảng xem trước; trả về true nếu người dùng đồng ý xuất.
     */
    public static boolean xacNhan(Window owner, String tieuDe, String[] cot, List<Object[]> dong) {
        DlgXemTruocXuat dlg = new DlgXemTruocXuat(owner, tieuDe, cot, dong);
        dlg.setVisible(true);
        return dlg.dongY;
    }
}
