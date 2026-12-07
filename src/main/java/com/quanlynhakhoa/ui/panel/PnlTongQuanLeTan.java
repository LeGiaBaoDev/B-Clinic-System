package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import com.quanlynhakhoa.dao.HoaDonDAO;
import com.quanlynhakhoa.dao.LichHenDAO;
import com.quanlynhakhoa.dao.PhieuKhamDAO;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.RED;
import static com.quanlynhakhoa.ui.component.UiConstants.RED_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_DARK;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.ui.dialog.HopThoaiLoi;

/**
 * Tổng quan dành cho lễ tân: việc cần xử lý ngay khi mở ứng dụng.
 */
public class PnlTongQuanLeTan extends JPanel {

    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy",
            Locale.of("vi", "VN"));
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color CAM = new Color(0xB7791F);
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");

    private final TaiKhoan taiKhoan;
    private final Consumer<String> moTrang;
    private final LichHenDAO lichHenDAO = new LichHenDAO();
    private final PhieuKhamDAO phieuKhamDAO = new PhieuKhamDAO();
    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

    private final JLabel lblNgay = new JLabel(" ");
    private final JLabel lblLoi = new JLabel(" ");
    private final JLabel lblLichHen = new JLabel("—");
    private final JLabel lblLichHenSub = new JLabel(" ");
    private final JLabel lblChoKham = new JLabel("—");
    private final JLabel lblChoKhamSub = new JLabel(" ");
    private final JLabel lblChuaThanhToan = new JLabel("—");
    private final JLabel lblChuaThanhToanSub = new JLabel(" ");
    private final JLabel lblDoanhThu = new JLabel("—");
    private final JLabel lblDoanhThuSub = new JLabel(" ");
    private final JLabel lblHuy = new JLabel("0");
    private final JLabel lblThanhCong = new JLabel("0");
    private final JLabel lblConCho = new JLabel("0");
    private final BieuDoDoanhThu bieuDo = new BieuDoDoanhThu();

    private final DefaultTableModel modelLich = new DefaultTableModel(
            new String[]{"GIỜ", "BỆNH NHÂN", "NHA SĨ", "TRẠNG THÁI"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    /** Tạo trang tổng quan cho lễ tân đang đăng nhập. */
    public PnlTongQuanLeTan(TaiKhoan taiKhoan, Consumer<String> moTrang) {
        super(new BorderLayout(0, 14));
        this.taiKhoan = taiKhoan;
        this.moTrang = moTrang;
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 20, 24));
        add(taoDau(), BorderLayout.NORTH);
        add(taoNoiDung(), BorderLayout.CENTER);
        lamMoi();
    }

    /** Tải lại số liệu tổng quan chạy nền. */
    public void lamMoi() {
        lblNgay.setText("Hôm nay, " + LocalDate.now().format(NGAY));
        lblLoi.setText(" ");
        new SwingWorker<DuLieu, Void>() {
            @Override
            protected DuLieu doInBackground() {
                LocalDate today = LocalDate.now();
                List<LichHenDAO.TomTat> lichTuan = lichHenDAO.layTomTat(today, today.plusDays(7));
                List<LichHenDAO.TomTat> lich = lichTuan.stream()
                        .filter(lh -> lh.ngayGioHen().toLocalDate().equals(today)).toList();
                int cho = phieuKhamDAO.demDangCho(today);
                List<HoaDonDAO.DongDanhSach> hoaDon = hoaDonDAO.layDanhSach(today, today, null);
                Map<String, BigDecimal> tong = new LinkedHashMap<>();
                BigDecimal doanhThu = HoaDonDAO.tinhTongDanhSach(hoaDon.stream()
                        .filter(dong -> dong.hoaDon().isTrangThai()).map(HoaDonDAO.DongDanhSach::tongThanhToan));
                List<HoaDon> chuaTra = new ArrayList<>();
                for (HoaDonDAO.DongDanhSach dong : hoaDon) {
                    HoaDon hd = dong.hoaDon();
                    BigDecimal tien = dong.tongThanhToan();
                    tong.put(hd.getMaHD(), tien);
                    if (!hd.isTrangThai()) {
                        chuaTra.add(hd);
                    }
                }
                return new DuLieu(lich, cho, chuaTra, tong, doanhThu, hoaDonDAO.doanhThuTheoNgay(today, 7));
            }

            @Override
            protected void done() {
                try {
                    hienThi(get());
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    HopThoaiLoi.hien(PnlTongQuanLeTan.this, e.getCause(),
                            "Không thể tải tổng quan lễ tân.");
                    lblLoi.setText("Không tải được dữ liệu.");
                }
            }
        }.execute();
    }

    /** Dựng phần đầu trang gồm lời chào và nút nhanh. */
    private JPanel taoDau() {
        JPanel dau = new JPanel(new BorderLayout(16, 0));
        dau.setOpaque(false);
        JPanel chu = new JPanel();
        chu.setOpaque(false);
        chu.setLayout(new BoxLayout(chu, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Tổng quan");
        title.setFont(bold(22));
        title.setForeground(TEXT);
        lblNgay.setFont(font(11));
        lblNgay.setForeground(MUTED);
        chu.add(title);
        chu.add(Box.createVerticalStrut(4));
        chu.add(lblNgay);
        dau.add(chu, BorderLayout.WEST);
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        JButton lamMoi = PnlTongQuanQuanLy.button("Làm mới", LineIcon.Type.CHART, false);
        lamMoi.addActionListener(e -> lamMoi());
        nut.add(lamMoi);
        dau.add(nut, BorderLayout.EAST);
        return dau;
    }

    /** Dựng phần nội dung chính của trang. */
    private JPanel taoNoiDung() {
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(taoTheSoLieu(), BorderLayout.NORTH);
        body.add(taoHaiCot(), BorderLayout.CENTER);
        return body;
    }

    /** Dựng hàng thẻ số liệu. */
    private JPanel taoTheSoLieu() {
        JPanel p = new JPanel(new GridLayout(1, 5, 12, 0));
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(0, 96));
        p.add(the("Tổng lịch hẹn hôm nay", lblLichHen, lblLichHenSub, LineIcon.Type.CALENDAR));
        p.add(the("Bệnh nhân chờ khám", lblChoKham, lblChoKhamSub, LineIcon.Type.CLOCK));
        p.add(the("Hóa đơn chưa thanh toán", lblChuaThanhToan, lblChuaThanhToanSub, LineIcon.Type.INVOICE));
        p.add(the("Doanh thu trong ngày", lblDoanhThu, lblDoanhThuSub, LineIcon.Type.CHART));
        p.add(theTienDo());
        return p;
    }

    /** Tạo một thẻ số liệu có biểu tượng. */
    private JPanel the(String title, JLabel value, JLabel sub, LineIcon.Type icon) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(12, 14, 10, 14));
        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.setOpaque(false);
        JLabel nhan = new JLabel(title);
        nhan.setFont(font(11));
        nhan.setForeground(MUTED);
        header.add(nhan, BorderLayout.CENTER);
        header.add(new JLabel(new LineIcon(icon, TEAL, 16)), BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        value.setFont(bold(26));
        value.setForeground(TEXT);
        card.add(value, BorderLayout.CENTER);
        sub.setFont(font(9));
        sub.setForeground(MUTED);
        card.add(sub, BorderLayout.SOUTH);
        return card;
    }

    /** Dựng thẻ tiến độ trong ngày. */
    private JPanel theTienDo() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(12, 14, 10, 14));
        JLabel nhan = new JLabel("Tiến độ lịch hẹn hôm nay");
        nhan.setFont(font(11));
        nhan.setForeground(MUTED);
        card.add(nhan, BorderLayout.NORTH);
        JPanel so = new JPanel(new GridLayout(1, 3, 6, 0));
        so.setOpaque(false);
        so.add(oSo(lblHuy, "Đã hủy", RED));
        so.add(oSo(lblThanhCong, "Hoàn tất", GREEN));
        so.add(oSo(lblConCho, "Còn chờ", CAM));
        card.add(so, BorderLayout.CENTER);
        return card;
    }

    /** Tạo ô hiển thị một số kèm tên. */
    private JPanel oSo(JLabel value, String ten, Color mau) {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setOpaque(false);
        value.setFont(bold(22));
        value.setForeground(mau);
        JLabel l = new JLabel(ten);
        l.setFont(font(9));
        l.setForeground(MUTED);
        p.add(value, BorderLayout.CENTER);
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    /** Dựng hai cột bảng lịch và bảng việc cần xử lý. */
    private JPanel taoHaiCot() {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0;
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 0.6;
        g.insets = new Insets(0, 0, 0, 14);
        row.add(taoBang("Lịch hẹn hôm nay (đã đến)", modelLich), g);
        g.gridx = 1;
        g.weightx = 0.4;
        g.insets = new Insets(0, 0, 0, 0);
        SurfacePanel bd = new SurfacePanel(new BorderLayout(0, 8));
        bd.setBorder(new EmptyBorder(14, 16, 12, 16));
        JLabel t = new JLabel("Doanh thu 7 ngày gần nhất (triệu đồng)");
        t.setFont(bold(14));
        t.setForeground(TEXT);
        bd.add(t, BorderLayout.NORTH);
        bd.add(bieuDo, BorderLayout.CENTER);
        row.add(bd, g);
        return row;
    }

    /** Tạo thẻ chứa bảng có tiêu đề. */
    private JPanel taoBang(String tieuDe, DefaultTableModel model) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 12, 16));
        JLabel title = new JLabel(tieuDe);
        title.setFont(bold(14));
        title.setForeground(TEXT);
        card.add(title, BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setRowHeight(34);
        table.setFont(font(12));
        table.getTableHeader().setFont(bold(10));
        table.getTableHeader().setBackground(new Color(0xF7F9FB));
        table.getTableHeader().setForeground(MUTED);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xEDF1F5));
        table.setSelectionBackground(new Color(0xEFF6F5));
        table.setSelectionForeground(TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(0).setCellRenderer(center);
        table.getColumnModel().getColumn(3).setCellRenderer(new ChipRenderer());
        JScrollPane scr = new JScrollPane(table);
        scr.setBorder(BorderFactory.createLineBorder(BORDER));
        scr.getViewport().setBackground(Color.WHITE);
        card.add(scr, BorderLayout.CENTER);
        return card;
    }

    /** Đưa dữ liệu đã tải lên các thẻ và bảng. */
    private void hienThi(DuLieu d) {
        long huy = d.lich().stream().filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_HUY).count();
        long xong = d.lich().stream().filter(lh -> lh.trangThai() == TrangThaiLichHen.HOAN_TAT).count();
        lblLichHen.setText(String.valueOf(d.lich().size()));
        lblLichHenSub.setText("Gồm cả lịch đã hủy");
        lblHuy.setText(String.valueOf(huy));
        lblThanhCong.setText(String.valueOf(xong));
        lblConCho.setText(String.valueOf(d.lich().size() - huy - xong));
        lblChoKham.setText(String.valueOf(d.choKham()));
        // lịch "Đã đến" = đã tiếp nhận nhưng chưa khám xong, tức đang ở phòng chờ hoặc trong phòng khám
        List<String> dangCho = d.lich().stream().filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_DEN)
                .sorted((a, b) -> a.ngayGioHen().compareTo(b.ngayGioHen())).map(LichHenDAO.TomTat::tenKH).toList();
        lblChoKhamSub.setText(d.choKham() == 0 ? "Phòng chờ đang trống"
                : dangCho.isEmpty() ? "Đang chờ trong phòng khám"
                : String.join(", ", dangCho.subList(0, Math.min(2, dangCho.size())))
                + (dangCho.size() > 2 ? " +" + (dangCho.size() - 2) : ""));
        lblChoKhamSub.setToolTipText(dangCho.isEmpty() ? null : String.join(", ", dangCho));
        lblChuaThanhToan.setText(String.valueOf(d.chuaThanhToan().size()));
        lblChuaThanhToanSub.setText(d.chuaThanhToan().isEmpty() ? "Không còn công nợ hôm nay"
                : "Còn phải thu: " + tien(d.chuaThanhToan().stream().map(hd -> d.tong().getOrDefault(hd.getMaHD(),
                        BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add)));
        lblDoanhThu.setText(tien(d.doanhThu()));
        lblDoanhThuSub.setText("Hóa đơn lập hôm nay đã thanh toán");
        modelLich.setRowCount(0);
        bieuDo.setPoints(d.doanhThu7());
        d.lich().stream().filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_DEN)
                .sorted((a, b) -> a.ngayGioHen().compareTo(b.ngayGioHen()))
                .forEach(lh -> modelLich.addRow(new Object[]{
            lh.ngayGioHen().format(GIO),
            lh.tenKH(),
            lh.tenNV(),
            nhanTrangThai(lh.trangThai())}));

    }

    /** Lấy tên hiển thị của trạng thái lịch hẹn. */
    private static String nhanTrangThai(TrangThaiLichHen tt) {
        return switch (tt) {
            case DA_DAT ->
                "Đã đặt";
            case DA_DEN ->
                "Đã đến";
            case HOAN_TAT ->
                "Hoàn tất";
            case DA_HUY ->
                "Đã hủy";
        };
    }

    /** Định dạng số tiền hiển thị. */
    private static String tien(BigDecimal so) {
        DecimalFormat f = new DecimalFormat("#,##0",
                DecimalFormatSymbols.getInstance(Locale.of("vi", "VN")));
        return f.format(so == null ? BigDecimal.ZERO : so) + " ₫";
    }

    /** Vẽ ô trạng thái dạng nhãn bo tròn. */
    private static final class ChipRenderer extends JLabel implements TableCellRenderer {

        private Color nen = Color.WHITE;
        private Color chipNen = Color.WHITE;

        /** Tạo renderer nhãn bo tròn. */
        ChipRenderer() {
            setHorizontalAlignment(CENTER);
            setFont(bold(10));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            String text = String.valueOf(v);
            setText(text);
            nen = sel ? new Color(0xEFF6F5) : Color.WHITE;
            switch (text) {
                case "Đã đến" -> {
                    chipNen = TEAL_LIGHT;
                    setForeground(TEAL_DARK);
                }
                case "Đã đặt" -> {
                    chipNen = new Color(0xFFF4DB);
                    setForeground(CAM);
                }
                case "Hoàn tất" -> {
                    chipNen = new Color(0xE6F5EC);
                    setForeground(GREEN);
                }
                case "Đã hủy" -> {
                    chipNen = RED_LIGHT;
                    setForeground(RED);
                }
                default -> {
                    chipNen = new Color(0xF1F3F6);
                    setForeground(MUTED);
                }
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(nen);
            g.fillRect(0, 0, getWidth(), getHeight());
            int w = g.getFontMetrics(getFont()).stringWidth(getText()) + 18, h = 22;
            g.setColor(chipNen);
            g.fillRoundRect((getWidth() - w) / 2, (getHeight() - h) / 2, w, h, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Biểu đồ doanh thu theo ngày, số trên cột tính bằng triệu đồng. */
    private static final class BieuDoDoanhThu extends JPanel {

        private Map<LocalDate, BigDecimal> diem = Map.of();

        /** Tạo biểu đồ rỗng. */
        BieuDoDoanhThu() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 160));
        }

        /** Đặt dữ liệu các ngày và vẽ lại. */
        void setPoints(Map<LocalDate, BigDecimal> diem) {
            this.diem = diem;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(font(10));
            FontMetrics fm = g.getFontMetrics();
            int n = Math.max(1, diem.size());
            int base = getHeight() - 22, max = Math.max(0, base - 26);
            double step = getWidth() / (double) n;
            double cao = diem.values().stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0);
            int i = 0;
            for (Map.Entry<LocalDate, BigDecimal> e : diem.entrySet()) {
                int w = Math.max(14, Math.min(40, (int) step - 16));
                int h = cao <= 0 ? 0 : (int) (e.getValue().doubleValue() / cao * max);
                int x = (int) (step * i + (step - w) / 2), y = base - h;
                g.setColor(i == n - 1 ? TEAL_DARK : new Color(0xB6DEDC));
                g.fill(new RoundRectangle2D.Double(x, y, w, Math.max(h, 2), 3, 3));
                g.setColor(MUTED);
                String so = e.getValue().movePointLeft(6).setScale(2, java.math.RoundingMode.HALF_UP)
                        .stripTrailingZeros().toPlainString();
                g.drawString(so, x + (w - fm.stringWidth(so)) / 2, Math.max(12, y - 5));
                String ngay = e.getKey().format(NGAY_NGAN);
                g.drawString(ngay, (int) (step * i + (step - fm.stringWidth(ngay)) / 2), base + 16);
                i++;
            }
            g.dispose();
        }
    }

    /** Dữ liệu tải về: lịch hẹn, số phiếu chờ, hóa đơn và doanh thu. */
    private record DuLieu(List<LichHenDAO.TomTat> lich, int choKham,
            List<HoaDon> chuaThanhToan, Map<String, BigDecimal> tong,
            BigDecimal doanhThu, Map<LocalDate, BigDecimal> doanhThu7) {

    }
}
