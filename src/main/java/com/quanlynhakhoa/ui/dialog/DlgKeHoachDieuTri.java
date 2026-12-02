package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

/**
 * Lộ trình điều trị một trang A4 để nha sĩ đưa bệnh nhân; vẽ từ Swing rồi lưu
 * PDF (không cần nhúng font).
 */
public final class DlgKeHoachDieuTri extends JDialog {

    /**
     * Một buổi của lộ trình; rang dạng "16,17" hoặc null.
     */
    public record Buoi(String ngay, String gio, String rang, String noiDung) {

    }

    /**
     * Dữ liệu in lộ trình: bệnh nhân, nha sĩ, dịch vụ nhiều buổi và các buổi
     * (buổi 1 là hôm nay).
     */
    public record DuLieu(String maHoSo, String tenBenhNhan, String ngaySinh, String dienThoai, String ngayLap,
            String nhaSi, String chanDoan, String dichVu, List<Buoi> buoi) {

    }

    private static final double[] CAN = {0.08, 0.17, 0.12, 0.23, 0.40};
    private static final int RONG = 794;
    private static final int CAO = 1123; // A4 ở 96 dpi

    private final DuLieu dl;
    private final JPanel trang;

    /**
     * Tạo hộp thoại xem lộ trình điều trị.
     */
    private DlgKeHoachDieuTri(Window owner, DuLieu dl) {
        super(owner, "Lộ trình điều trị", ModalityType.APPLICATION_MODAL);
        this.dl = dl;
        this.trang = taoTrang();
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(12, 14, 12, 14));
        JScrollPane cuon = new JScrollPane(trang);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        root.add(cuon, BorderLayout.CENTER);
        JButton luu = new JButton("Lưu PDF");
        luu.setBackground(TEAL);
        luu.setForeground(Color.WHITE);
        luu.setFont(bold(12));
        luu.addActionListener(e -> luuPdf());
        JButton dong = new JButton("Đóng");
        dong.addActionListener(e -> dispose());
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.add(dong);
        nut.add(luu);
        root.add(nut, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(RONG + 70, 780);
        setLocationRelativeTo(owner);
    }

    /**
     * Mở hộp thoại xem và lưu PDF lộ trình.
     */
    public static void hien(Window owner, DuLieu dl) {
        new DlgKeHoachDieuTri(owner, dl).setVisible(true);
    }

    /**
     * Dựng trang lộ trình khổ A4.
     */
    private JPanel taoTrang() {
        JPanel p = new JPanel(new BorderLayout(0, 10)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(RONG, CAO);
            }
        };
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(30, 36, 28, 36));

        JPanel dau = new JPanel();
        dau.setOpaque(false);
        dau.setLayout(new BoxLayout(dau, BoxLayout.Y_AXIS));
        dau.add(thuongHieu());
        dau.add(Box.createVerticalStrut(14));
        dau.add(giuaTrang("LỘ TRÌNH ĐIỀU TRỊ", bold(21), TEXT));
        dau.add(Box.createVerticalStrut(4));
        dau.add(giuaTrang(dl.ngayLap(), font(11), MUTED));
        dau.add(Box.createVerticalStrut(12));

        dau.add(luoi(new String[][]{
            {"Mã hồ sơ", dl.maHoSo(), "Họ và tên", dl.tenBenhNhan()},
            {"Ngày sinh", dl.ngaySinh(), "Điện thoại", dl.dienThoai()},
            {"Nha sĩ", dl.nhaSi(), "Chẩn đoán", dl.chanDoan()}}));
        dau.add(muc("Dịch vụ", dl.dichVu()));
        dau.add(Box.createVerticalStrut(10));
        p.add(dau, BorderLayout.NORTH);

        JPanel giua = new JPanel(new BorderLayout(0, 10));
        giua.setOpaque(false);
        giua.add(bang(), BorderLayout.NORTH);
        p.add(giua, BorderLayout.CENTER);

        JPanel chan = new JPanel();
        chan.setOpaque(false);
        chan.setLayout(new BoxLayout(chan, BoxLayout.Y_AXIS));
        chan.add(Box.createVerticalStrut(14));
        chan.add(chuKy());
        p.add(chan, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Dòng chữ căn giữa nhưng cùng mép trái với các khối khác để BoxLayout
     * không lệch.
     */
    private static JPanel giuaTrang(String text, java.awt.Font f, Color c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = new JLabel(text, JLabel.CENTER);
        l.setFont(f);
        l.setForeground(c);
        p.add(l, BorderLayout.CENTER);
        return p;
    }

    /**
     * Dựng bảng thông tin nhiều dòng hai cột.
     */
    private static JPanel luoi(String[][] hang) {
        JPanel g = new JPanel(new java.awt.GridLayout(hang.length, 2, 24, 0));
        g.setOpaque(false);
        g.setAlignmentX(LEFT_ALIGNMENT);
        for (String[] h : hang) {
            g.add(muc(h[0], h[1]));
            g.add(muc(h[2], h[3]));
        }
        return g;
    }

    /**
     * Dựng phần thương hiệu phòng khám.
     */
    private JPanel thuongHieu() {
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        java.net.URL logoUrl = getClass().getResource("/images/logo.png");
        if (logoUrl != null) {
            javax.swing.ImageIcon logo = new javax.swing.ImageIcon(logoUrl);
            brand.add(new JLabel(new javax.swing.ImageIcon(logo.getImage()
                    .getScaledInstance(-1, 50, java.awt.Image.SCALE_SMOOTH))), BorderLayout.WEST);
        }
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(chu("NHA KHOA B-CLINIC", bold(14), TEXT));
        t.add(chu("Địa chỉ: 12 Nguyễn Văn Bảo, phường Hạnh Thông, TP. Hồ Chí Minh", font(10), TEXT));
        t.add(chu("Số điện thoại: 0372415720", font(10), TEXT));
        brand.add(t, BorderLayout.CENTER);
        return brand;
    }

    /**
     * Dựng phần chữ ký cuối trang.
     */
    private JPanel chuKy() {
        JPanel ky = new JPanel(new java.awt.GridLayout(1, 2, 20, 0));
        ky.setOpaque(false);
        ky.setAlignmentX(LEFT_ALIGNMENT);
        ky.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        ky.add(khoiKy("Bác sĩ", "(Ký và ghi rõ họ tên)", dl.nhaSi()));
        ky.add(khoiKy("Khách hàng", "(Ký và ghi rõ họ tên)", dl.tenBenhNhan()));
        return ky;
    }

    /**
     * Dựng một khối chữ ký.
     */
    private static JPanel khoiKy(String vai, String ghiChu, String ten) {
        JPanel k = new JPanel();
        k.setOpaque(false);
        k.setLayout(new BoxLayout(k, BoxLayout.Y_AXIS));
        JLabel a = chu(vai, bold(11), TEXT);
        a.setAlignmentX(CENTER_ALIGNMENT);
        JLabel b = chu(ghiChu, font(10), MUTED);
        b.setAlignmentX(CENTER_ALIGNMENT);
        JLabel c = chu(gt(ten), bold(11), TEXT);
        c.setAlignmentX(CENTER_ALIGNMENT);
        k.add(a);
        k.add(b);
        k.add(Box.createVerticalStrut(46));
        k.add(c);
        return k;
    }

    /**
     * Dựng bảng các buổi điều trị.
     */
    private JPanel bang() {
        JPanel b = new JPanel(new GridBagLayout());
        b.setOpaque(false);
        b.setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, new Color(0x6B7A8F)));
        hang(b, 0, new String[]{"Buổi", "Ngày", "Giờ", "Răng số", "Nội dung"}, true);
        int y = 1;
        for (Buoi d : dl.buoi()) {
            String rang = d.rang() == null || d.rang().isBlank() ? "" : com.quanlynhakhoa.util.SoRang.hienThi(d.rang());
            hang(b, y, new String[]{String.valueOf(y), d.ngay(), d.gio(), rang,
                d.noiDung() == null ? "" : d.noiDung()}, false);
            y++;
        }
        return b;
    }

    /**
     * Thêm một hàng vào bảng các buổi.
     */
    private static void hang(JPanel b, int y, String[] o, boolean dam) {
        for (int i = 0; i < o.length; i++) {
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = i;
            g.gridy = y;
            g.weightx = CAN[i];
            g.fill = GridBagConstraints.BOTH;
            int canh = JLabel.LEFT;
            JLabel l = oBang(o[i], dam, canh, (int) (CAN[i] * 600));
            b.add(l, g);
        }
    }

    /**
     * Tạo một ô của bảng.
     */
    private static JLabel oBang(String text, boolean dam, int canh, int rong) {
        JLabel l = new JLabel("<html><div style='width:" + Math.max(18, rong - 14) + "px'>"
                + esc(text).replace("\n", "<br>") + "</div></html>");
        l.setFont(dam ? bold(11) : font(11));
        l.setForeground(TEXT);
        l.setHorizontalAlignment(canh);
        l.setVerticalAlignment(JLabel.CENTER);
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(0x6B7A8F)), new EmptyBorder(5, 4, 5, 4)));
        return l;
    }

    /**
     * Tạo dòng chữ với font và màu cho trước.
     */
    private static JLabel chu(String text, java.awt.Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    /**
     * Tạo một mục gồm nhãn và giá trị.
     */
    private static JPanel muc(String nhan, String giaTri) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(2, 0, 2, 0));
        JLabel n = new JLabel(nhan + ":");
        n.setFont(bold(11));
        n.setForeground(MUTED);
        n.setPreferredSize(new Dimension(96, 18));
        n.setVerticalAlignment(JLabel.TOP);
        JLabel v = new JLabel("<html><div style='width:520px'>" + esc(gt(giaTri)) + "</div></html>");
        v.setFont(font(11));
        v.setForeground(TEXT);
        p.add(n, BorderLayout.WEST);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    /**
     * Trả dấu gạch khi giá trị trống.
     */
    private static String gt(String s) {
        return s == null || s.isBlank() ? "—" : s.trim();
    }

    /**
     * Thoát ký tự đặc biệt để đưa vào HTML.
     */
    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Lưu lộ trình ra file PDF.
     */
    private void luuPdf() {
        JFileChooser chon = new JFileChooser();
        chon.setSelectedFile(new File("lo-trinh-dieu-tri-" + (dl.maHoSo() == null ? "bn" : dl.maHoSo()) + ".pdf"));
        if (chon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chon.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        try {
            BufferedImage image = new BufferedImage(RONG * 4, CAO * 4, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, image.getWidth(), image.getHeight());
            g2.scale(4, 4);
            trang.setSize(RONG, CAO);
            trang.doLayout();
            trang.printAll(g2);
            g2.dispose();
            try (PDDocument doc = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                PDImageXObject img = LosslessFactory.createFromImage(doc, image);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(img, 0, 0, page.getMediaBox().getWidth(), page.getMediaBox().getHeight());
                }
                doc.save(file);
            }
            JOptionPane.showMessageDialog(this, "Đã lưu lộ trình điều trị:\n" + file.getAbsolutePath(),
                    "Lưu PDF thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | SecurityException e) {
            JOptionPane.showMessageDialog(this, "Không thể lưu file PDF: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
