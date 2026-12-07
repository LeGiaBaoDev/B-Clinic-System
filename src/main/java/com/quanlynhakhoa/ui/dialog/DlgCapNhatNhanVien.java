package com.quanlynhakhoa.ui.dialog;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;

import com.quanlynhakhoa.dao.TaiKhoanDAO;
import com.quanlynhakhoa.entity.TaiKhoan;

/**
 * Hộp thoại sửa thông tin nhân viên và tài khoản.
 */
public class DlgCapNhatNhanVien extends JDialog {

    /**
     * Tạo hộp thoại sửa nhân viên và tài khoản.
     */
    public DlgCapNhatNhanVien(Window owner, TaiKhoan taiKhoan, Runnable daLuu) {
        super(owner, "Cập nhật nhân viên và tài khoản", ModalityType.APPLICATION_MODAL);
        var form = new DlgThemNhanVien.NoiDung(new TaiKhoanDAO()::capNhatNhanVienVaTaiKhoan,
                nv -> {
                    dispose();
                    daLuu.run();
                }, this::dispose, taiKhoan,
                () -> JOptionPane.showConfirmDialog(this,
                        "Khóa tài khoản " + taiKhoan.getTenTK() + "? Nhân viên sẽ không thể đăng nhập.",
                        "Xác nhận khóa tài khoản", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION);
        setContentPane(form);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                form.yeuCauDong();
            }
        });
        getRootPane().setDefaultButton(form.nutLuu());
        getRootPane().registerKeyboardAction(e -> form.yeuCauDong(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(680, bounds.width - 32), Math.min(690, bounds.height - 40));
        setMinimumSize(new Dimension(560, 480));
        setLocationRelativeTo(owner);
    }

}
