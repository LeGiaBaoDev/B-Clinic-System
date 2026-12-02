package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.LichHenDAO;
import com.quanlynhakhoa.exception.BusinessException;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.util.SoRang;
import com.toedter.calendar.JDateChooser;

/**
 * Lộ trình điều trị nhiều buổi. Bước 1: nha sĩ nhập các buổi sau buổi đang khám
 * (ngày trong khoảng quy định, giờ trống của chính nha sĩ, răng tự nhập, nội
 * dung). Bước 2: xem dòng thời gian, "Thay đổi" để quay lại sửa.
 */
public final class DlgLoTrinh extends JDialog {

    private static final int TOI_DA_BUOI = 4; // gồm buổi đang khám
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final Color CAM = new Color(0xE08A00);

    /**
     * Một buổi sau buổi đang khám.
     */
    public record Buoi(LocalDate ngay, LocalTime gio, String rang, String noiDung) {

    }

    private final LichHenDAO lichHenDAO = new LichHenDAO();
    private final String maKH;
    private final String maNV;
    private final String maDV;
    private final LocalDate min;
    private final LocalDate max;
    private final List<Dong> dong = new ArrayList<>();
    private final JPanel luoi = new JPanel(new GridBagLayout());
    private final JPanel dongThoiGian = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final JButton btnThem = new JButton("+ Thêm buổi");
    private final JButton btnXacNhanBuoc1 = new JButton("Xác nhận lộ trình");
    private final CardLayout the = new CardLayout();
    private final JPanel gocBuoc = new JPanel(the);
    private List<Buoi> ketQua;

    /**
     * Tạo hộp thoại lập lộ trình điều trị.
     */
    private DlgLoTrinh(Window owner, String tenDot, String maKH, String maNV, String maDV, List<Buoi> hienTai) {
        super(owner, "Lộ trình điều trị · " + tenDot, ModalityType.APPLICATION_MODAL);
        this.maKH = maKH;
        this.maNV = maNV;
        this.maDV = maDV;
        QuyDinhLichHen quyDinh = QuyDinhLichHen.macDinh();
        LocalDate homNay = LocalDate.now(ZONE);
        min = homNay.plusDays(quyDinh.taiKhamMinNgay());
        max = homNay.plusDays(quyDinh.taiKhamMaxNgay());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BACKGROUND);
        root.setBorder(new EmptyBorder(14, 16, 12, 16));
        gocBuoc.setOpaque(false);
        gocBuoc.add(taoBuoc1(), "NHAP");
        gocBuoc.add(taoBuoc2(), "XEM");
        root.add(gocBuoc, BorderLayout.CENTER);
        setContentPane(root);

        if (hienTai == null || hienTai.isEmpty()) {
            themDong(null);
        } else {
            hienTai.forEach(this::themDong);
        }
        capNhat();
        setMinimumSize(new Dimension(880, 380));
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * @return các buổi sau buổi đang khám (buổi 2, 3, ...), hoặc null nếu nha
     * sĩ đóng hộp thoại không xác nhận
     */
    public static List<Buoi> mo(Window owner, String tenDot, String maKH, String maNV, String maDV, List<Buoi> hienTai) {
        DlgLoTrinh d = new DlgLoTrinh(owner, tenDot, maKH, maNV, maDV, hienTai);
        d.setVisible(true);
        return d.ketQua;
    }

    // ---------------------------------------------------------------- bước 1
    /**
     * Dựng bước 1: nhập các buổi điều trị.
     */
    private JPanel taoBuoc1() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        JLabel ghiChu = new JLabel("Ngày chọn từ " + vn(min) + " đến " + vn(max) + "; mỗi buổi phải sau buổi trước.");
        ghiChu.setFont(font(11));
        ghiChu.setForeground(MUTED);
        p.add(ghiChu, BorderLayout.NORTH);

        luoi.setOpaque(false);
        JPanel goc = new JPanel(new BorderLayout());
        goc.setOpaque(false);
        goc.add(luoi, BorderLayout.NORTH);
        JScrollPane cuon = new JScrollPane(goc);
        cuon.setBorder(BorderFactory.createLineBorder(BORDER));
        cuon.setPreferredSize(new Dimension(840, 210)); // dài hơn thì cuộn
        cuon.getViewport().setBackground(Color.WHITE);
        p.add(cuon, BorderLayout.CENTER);

        btnThem.addActionListener(e -> {
            if (dong.size() + 1 < TOI_DA_BUOI) {
                themDong(null);
                capNhat();
            }
        });
        JButton btnHuy = new JButton("Hủy");
        btnHuy.addActionListener(e -> dispose());
        btnXacNhanBuoc1.setBackground(TEAL);
        btnXacNhanBuoc1.setForeground(Color.WHITE);
        btnXacNhanBuoc1.setFont(bold(13));
        btnXacNhanBuoc1.addActionListener(e -> {
            veThoiGian();
            the.show(gocBuoc, "XEM");
        });
        for (JButton b : new JButton[]{btnThem, btnHuy, btnXacNhanBuoc1}) {
            b.setPreferredSize(new Dimension(150, 36));
        }
        JPanel chan = new JPanel(new BorderLayout());
        chan.setOpaque(false);
        JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        trai.setOpaque(false);
        trai.add(btnThem);
        JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        phai.setOpaque(false);
        phai.add(btnHuy);
        phai.add(btnXacNhanBuoc1);
        chan.add(trai, BorderLayout.WEST);
        chan.add(phai, BorderLayout.EAST);
        p.add(chan, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Thêm một dòng buổi điều trị.
     */
    private void themDong(Buoi b) {
        dong.add(new Dong(dong.size() + 2, b));
        veLuoi();
    }

    /**
     * Vẽ lại lưới các buổi điều trị.
     */
    private void veLuoi() {
        luoi.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        String[] tieuDe = {"Buổi", "Ngày", "Giờ", "Răng", "Nội dung", ""};
        for (int i = 0; i < tieuDe.length; i++) {
            c.gridx = i;
            c.gridy = 0;
            JLabel l = new JLabel(tieuDe[i]);
            l.setFont(font(10));
            l.setForeground(MUTED);
            luoi.add(l, c);
        }
        // buổi đang khám: làm mờ, không chọn được
        c.gridy = 1;
        c.gridx = 0;
        JLabel so1 = new JLabel("1");
        so1.setEnabled(false);
        luoi.add(so1, c);
        String[] mo = {vn(LocalDate.now(ZONE)), "đang khám", "", ""};
        for (int x = 1; x <= 4; x++) {
            c.gridx = x;
            JTextField o = new JTextField(mo[x - 1]);
            o.setEnabled(false);
            luoi.add(o, c);
        }
        int hang = 2;
        for (int i = 0; i < dong.size(); i++) {
            Dong d = dong.get(i);
            d.lblBuoi.setText(String.valueOf(i + 2));
            c.gridy = hang++;
            c.gridx = 0;
            c.weightx = 0;
            luoi.add(d.lblBuoi, c);
            c.gridx = 1;
            luoi.add(d.ngay, c);
            c.gridx = 2;
            luoi.add(d.gio, c);
            c.gridx = 3;
            c.weightx = 0.4;
            luoi.add(d.rang, c);
            c.gridx = 4;
            c.weightx = 1;
            luoi.add(d.noiDung, c);
            c.gridx = 5;
            c.weightx = 0;
            luoi.add(d.btnXoa, c);
        }
        luoi.revalidate();
        luoi.repaint();
    }

    /**
     * Một dòng nhập buổi điều trị trong lưới.
     */
    private final class Dong {

        final JLabel lblBuoi = new JLabel();
        final JDateChooser ngay = new JDateChooser();
        final JComboBox<String> gio = new JComboBox<>(new String[]{"—"});
        final JTextField rang = new JTextField(10);
        final JTextField noiDung = new JTextField(20);
        final JButton btnXoa = new JButton("Xóa");
        int dotNap;

        /**
         * Tạo dòng nhập một buổi điều trị.
         */
        Dong(int soBuoi, Buoi b) {
            lblBuoi.setText(String.valueOf(soBuoi));
            ngay.setDateFormatString("dd/MM/yyyy");
            ngay.setMinSelectableDate(Date.from(min.atStartOfDay(ZONE).toInstant()));
            ngay.setMaxSelectableDate(Date.from(max.atTime(23, 59, 59).atZone(ZONE).toInstant()));
            ngay.setPreferredSize(new Dimension(130, 30));
            btnXoa.setPreferredSize(new Dimension(64, 30));
            rang.setToolTipText("Số răng, ví dụ 28 hoặc 38, 48");
            ngay.addPropertyChangeListener("date", e -> {
                napGio(this, null);
                capNhat();
            });
            gio.addActionListener(e -> capNhat());
            rang.getDocument().addDocumentListener(thayDoi());
            noiDung.getDocument().addDocumentListener(thayDoi());
            btnXoa.addActionListener(e -> {
                dong.remove(this);
                veLuoi();
                capNhat();
            });
            if (b != null) {
                rang.setText(b.rang() == null ? "" : b.rang());
                noiDung.setText(b.noiDung() == null ? "" : b.noiDung());
                ngay.setDate(Date.from(b.ngay().atStartOfDay(ZONE).toInstant()));
                napGio(this, b.gio());
            }
        }

        /**
         * Lấy ngày đang chọn của dòng.
         */
        LocalDate ngayChon() {
            return ngay.getDate() == null ? null : ngay.getDate().toInstant().atZone(ZONE).toLocalDate();
        }

        /**
         * Lấy giờ đang chọn của dòng.
         */
        LocalTime gioChon() {
            Object g = gio.getSelectedItem();
            return g == null || "—".equals(g.toString()) ? null : LocalTime.parse(g.toString());
        }
    }

    /**
     * Tạo bộ nghe thay đổi nội dung ô nhập.
     */
    private javax.swing.event.DocumentListener thayDoi() {
        return new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                capNhat();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                capNhat();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                capNhat();
            }
        };
    }

    /**
     * Nạp giờ còn trống của chính nha sĩ cho ngày đã chọn; giữ lại giờ đã chọn
     * trước đó nếu còn trống.
     */
    private void napGio(Dong d, LocalTime giu) {
        final int dot = ++d.dotNap;
        d.gio.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"—"}));
        LocalDate ngay = d.ngayChon();
        if (ngay == null) {
            return;
        }
        new SwingWorker<List<java.time.LocalDateTime>, Void>() {
            @Override
            protected List<java.time.LocalDateTime> doInBackground() {
                return lichHenDAO.goiYKhungTrong(maKH, maNV, maDV, ngay);
            }

            @Override
            protected void done() {
                if (dot != d.dotNap) {
                    return;
                }
                try {
                    List<String> ds = new ArrayList<>();
                    ds.add("—");
                    get().forEach(g -> ds.add(g.toLocalTime().toString()));
                    d.gio.setModel(new javax.swing.DefaultComboBoxModel<>(ds.toArray(new String[0])));
                    if (giu != null && ds.contains(giu.toString())) {
                        d.gio.setSelectedItem(giu.toString());
                    }
                    d.gio.setToolTipText(ds.size() == 1 ? "Ngày này nha sĩ không còn giờ trống, chọn ngày khác." : null);
                } catch (Exception ex) {
                    d.gio.setToolTipText("Không tải được giờ trống.");
                }
                capNhat();
            }
        }.execute();
    }

    /**
     * Kiểm tra từng dòng; ô sai đổi viền cam (không hiện dòng chữ lỗi), nút xác
     * nhận chỉ bật khi hợp lệ.
     */
    private void capNhat() {
        boolean hopLe = !dong.isEmpty();
        LocalDate truoc = null;
        for (Dong d : dong) {
            LocalDate n = d.ngayChon();
            boolean ngayOk = n != null && !n.isBefore(min) && !n.isAfter(max) && (truoc == null || n.isAfter(truoc));
            if (ngayOk) {
                truoc = n;
            }
            boolean gioOk = d.gioChon() != null;
            boolean rangOk;
            try {
                rangOk = !SoRang.tach(d.rang.getText()).isEmpty();
            } catch (BusinessException e) {
                rangOk = false;
            }
            viền(d.ngay, !ngayOk && n != null);
            viền(d.gio, !gioOk && n != null);
            viền(d.rang, !rangOk && !d.rang.getText().isBlank());
            hopLe &= ngayOk && gioOk && rangOk;
        }
        btnXacNhanBuoc1.setEnabled(hopLe);
        btnThem.setEnabled(dong.size() + 1 < TOI_DA_BUOI);
    }

    /**
     * Đổi viền ô theo đúng hay sai.
     */
    private static void viền(JComponent c, boolean sai) {
        c.setBorder(sai ? BorderFactory.createLineBorder(CAM) : javax.swing.UIManager.getBorder(
                c instanceof JComboBox ? "ComboBox.border" : "TextField.border"));
    }

    // ---------------------------------------------------------------- bước 2
    /**
     * Dựng bước 2: xem dòng thời gian các buổi.
     */
    private JPanel taoBuoc2() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JLabel tieuDe = new JLabel("Lộ trình đã nhập");
        tieuDe.setFont(bold(14));
        p.add(tieuDe, BorderLayout.NORTH);
        dongThoiGian.setOpaque(false);
        JScrollPane cuon = new JScrollPane(dongThoiGian, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        cuon.setBorder(BorderFactory.createLineBorder(BORDER));
        cuon.setPreferredSize(new Dimension(840, 190));
        cuon.getViewport().setBackground(Color.WHITE);
        p.add(cuon, BorderLayout.CENTER);

        JButton btnDoi = new JButton("Thay đổi");
        btnDoi.addActionListener(e -> the.show(gocBuoc, "NHAP"));
        JButton btnOk = new JButton("Xác nhận");
        btnOk.setBackground(TEAL);
        btnOk.setForeground(Color.WHITE);
        btnOk.setFont(bold(13));
        btnOk.addActionListener(e -> {
            ketQua = new ArrayList<>();
            for (Dong d : dong) {
                String nd = d.noiDung.getText().trim();
                ketQua.add(new Buoi(d.ngayChon(), d.gioChon(), SoRang.chuanHoa(d.rang.getText()), nd.isEmpty() ? null : nd));
            }
            dispose();
        });
        for (JButton b : new JButton[]{btnDoi, btnOk}) {
            b.setPreferredSize(new Dimension(150, 36));
        }
        JPanel chan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        chan.setOpaque(false);
        chan.add(btnDoi);
        chan.add(btnOk);
        p.add(chan, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Vẽ dòng thời gian các buổi.
     */
    private void veThoiGian() {
        dongThoiGian.removeAll();
        dongThoiGian.add(theBuoi(1, "Đã khám", vn(LocalDate.now(ZONE)), "", "Buổi đang khám", true));
        int so = 2;
        for (Dong d : dong) {
            String nd = d.noiDung.getText().trim();
            dongThoiGian.add(theBuoi(so++, "Chờ khám", vn(d.ngayChon()) + " · " + d.gioChon(),
                    "Răng " + SoRang.hienThi(SoRang.chuanHoa(d.rang.getText())),
                    nd.isEmpty() ? "(chưa ghi nội dung)" : nd, false));
        }
        dongThoiGian.revalidate();
        dongThoiGian.repaint();
    }

    /**
     * Dựng thẻ hiển thị một buổi điều trị.
     */
    private JPanel theBuoi(int so, String trangThai, String thoiGian, String rang, String noiDung, boolean xong) {
        JPanel t = new JPanel();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.setBackground(Color.WHITE);
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, xong ? new Color(0x1B7A3E) : TEAL),
                new EmptyBorder(8, 4, 8, 14)));
        t.setPreferredSize(new Dimension(190, 150));
        JLabel a = new JLabel("Buổi " + so + " · " + trangThai);
        a.setFont(bold(12));
        t.add(a);
        for (String dongChu : new String[]{thoiGian, rang, noiDung}) {
            if (!dongChu.isEmpty()) {
                JLabel l = new JLabel("<html><div style='width:160px'>" + dongChu.replace("<", "&lt;") + "</div></html>");
                l.setFont(font(11));
                l.setForeground(MUTED);
                t.add(l);
            }
        }
        return t;
    }

    /**
     * Định dạng ngày để hiển thị.
     */
    private static String vn(LocalDate d) {
        return d == null ? "" : String.format("%02d/%02d/%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }
}
