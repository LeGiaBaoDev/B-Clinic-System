package com.quanlynhakhoa.ui.dialog;

import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

import com.quanlynhakhoa.util.SoRang;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

/** Chọn răng theo sơ đồ hệ FDI (hàm trên ở trên, hàm dưới ở dưới; bên phải của bệnh nhân nằm bên trái hình). */
public final class DlgChonRang extends JDialog {

    private static final int[][] VINH_VIEN = {
        {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28},
        {48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38}};
    private static final int[][] RANG_SUA = {
        {55, 54, 53, 52, 51, 61, 62, 63, 64, 65},
        {85, 84, 83, 82, 81, 71, 72, 73, 74, 75}};

    private final TreeSet<Integer> chon = new TreeSet<>();
    private final List<JToggleButton> nut = new ArrayList<>();
    private final JLabel lblDaChon = new JLabel();
    private boolean dongY;

    private DlgChonRang(Window owner, String tenThuThuat, List<Integer> hienTai) {
        super(owner, "Chọn răng · " + tenThuThuat, ModalityType.APPLICATION_MODAL);
        chon.addAll(hienTai);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(BACKGROUND);
        root.setBorder(new EmptyBorder(14, 16, 12, 16));

        CardLayout the = new CardLayout();
        JPanel luoi = new JPanel(the);
        luoi.setOpaque(false);
        luoi.add(taoLuoi(VINH_VIEN), "VV");
        luoi.add(taoLuoi(RANG_SUA), "SUA");
        JCheckBox chkSua = new JCheckBox("Răng sữa");
        chkSua.setOpaque(false);
        chkSua.setFont(font(11));
        chkSua.addActionListener(e -> the.show(luoi, chkSua.isSelected() ? "SUA" : "VV"));
        JLabel chuThich = new JLabel("Hàm trên ở trên, hàm dưới ở dưới; bấm vào răng để chọn hoặc bỏ chọn.");
        chuThich.setFont(font(11));
        chuThich.setForeground(MUTED);
        JPanel dau = new JPanel(new BorderLayout());
        dau.setOpaque(false);
        dau.add(chuThich, BorderLayout.CENTER);
        dau.add(chkSua, BorderLayout.EAST);
        root.add(dau, BorderLayout.NORTH);
        root.add(luoi, BorderLayout.CENTER);

        lblDaChon.setFont(bold(12));
        JButton btnXoa = new JButton("Bỏ chọn hết");
        btnXoa.addActionListener(e -> {
            chon.clear();
            dongBo();
        });
        JButton btnHuy = new JButton("Hủy");
        btnHuy.addActionListener(e -> dispose());
        JButton btnOk = new JButton("Chọn");
        btnOk.setBackground(TEAL);
        btnOk.setForeground(Color.WHITE);
        btnOk.setFont(bold(13));
        btnOk.addActionListener(e -> {
            dongY = true;
            dispose();
        });
        JPanel chan = new JPanel(new BorderLayout());
        chan.setOpaque(false);
        chan.add(lblDaChon, BorderLayout.CENTER);
        JPanel hang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        hang.setOpaque(false);
        hang.add(btnXoa);
        hang.add(btnHuy);
        hang.add(btnOk);
        chan.add(hang, BorderLayout.EAST);
        root.add(chan, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnOk);
        dongBo();
        pack();
        setMinimumSize(new Dimension(760, 0));
        setLocationRelativeTo(owner);
    }

    private JPanel taoLuoi(int[][] hang) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 14));
        p.setOpaque(false);
        for (int[] h : hang) {
            JPanel dong = new JPanel(new GridLayout(1, h.length, 3, 0));
            dong.setOpaque(false);
            for (int so : h) {
                JToggleButton b = new JToggleButton(String.valueOf(so));
                b.setFont(font(11));
                b.setMargin(new java.awt.Insets(2, 0, 2, 0));
                b.setPreferredSize(new Dimension(42, 34));
                b.setActionCommand(String.valueOf(so));
                b.addActionListener(e -> {
                    if (b.isSelected()) {
                        chon.add(so);
                    } else {
                        chon.remove(so);
                    }
                    dongBo();
                });
                nut.add(b);
                dong.add(b);
            }
            p.add(dong);
        }
        return p;
    }

    private void dongBo() {
        for (JToggleButton b : nut) {
            b.setSelected(chon.contains(Integer.parseInt(b.getActionCommand())));
        }
        lblDaChon.setText(chon.isEmpty() ? "Chưa chọn răng nào"
                : "Đã chọn " + chon.size() + " răng: " + SoRang.hienThi(SoRang.ghep(new ArrayList<>(chon))));
    }

    /**
     * Hiện hộp chọn răng.
     *
     * @return chuỗi răng đã chuẩn hóa ("16,17"), chuỗi rỗng nếu bỏ chọn hết, null nếu hủy
     */
    public static String chon(Window owner, String tenThuThuat, String hienTai) {
        DlgChonRang dlg = new DlgChonRang(owner, tenThuThuat, SoRang.tach(hienTai));
        dlg.setVisible(true);
        return dlg.dongY ? (dlg.chon.isEmpty() ? "" : SoRang.ghep(new ArrayList<>(dlg.chon))) : null;
    }
}
