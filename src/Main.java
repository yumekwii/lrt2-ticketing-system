import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

public class Main extends JFrame {

    private static final String[] STATION_NAMES = {
            "Antipolo",
            "Masinag (SM Masinag)",
            "Santolan (SM Marikina)",
            "Katipunan",
            "Anonas",
            "Araneta Center-Cubao",
            "Betty Go-Belmonte",
            "Gilmore",
            "J. Ruiz",
            "V. Mapa",
            "Pureza",
            "Legarda",
            "Recto (Doroteo Jose)",
            "Tutuban",
            "Divisoria",
            "Pier 4"
    };

    // Cumulative distance in km from Antipolo
    private static final double[] DISTANCES = {
            0.000,   // Antipolo
            2.232,   // Masinag
            4.027,   // Santolan
            5.997,   // Katipunan
            6.952,   // Anonas
            8.390,   // Araneta Center-Cubao
            9.554,   // Betty Go-Belmonte
            10.629,  // Gilmore
            11.557,  // J. Ruiz
            12.791,  // V. Mapa
            14.148,  // Pureza
            15.537,  // Legarda
            16.587,  // Recto
            17.637,  // Tutuban (estimated)
            18.487,  // Divisoria (estimated)
            19.487   // Pier 4 (estimated)
    };

    // Station codes (PL = Purple Line)
    private static final String[] CODES = {
            "EXT4","PL12","PL11","PL10","PL09",
            "PL08","PL07","PL06","PL05","PL04",
            "PL03","PL02","PL01","EXT1","EXT2","EXT3"
    };

    // ─── Colors ──────────────────────────────────────────────────────
    private static final Color PURPLE_DARK  = new Color(0x3B1A5E);
    private static final Color PURPLE_MID   = new Color(0x6A2FBF);
    private static final Color PURPLE_LIGHT = new Color(0xAD7EFF);
    private static final Color ACCENT_GOLD  = new Color(0xFFD166);
    private static final Color BG_CARD      = new Color(0x1A1230);
    private static final Color TEXT_WHITE   = new Color(0xF0ECFF);
    private static final Color TEXT_DIM     = new Color(0x9A8FB8);
    private static final Color GREEN_OK     = new Color(0x66FFB2);
    private static final Color RED_ERR      = new Color(0xFF6680);

    // ─── UI Components ───────────────────────────────────────────────
    private JComboBox<String> fromCombo;
    private JComboBox<String> toCombo;
    private JPanel resultPanel;

    public Main() {
        setTitle("LRT Line 2 — Fare Calculator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        initUI();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ─── Build UI ────────────────────────────────────────────────────
    private void initUI() {
        JPanel root = new GradientPanel();
        root.setLayout(new BorderLayout());
        root.setPreferredSize(new Dimension(520, 680));
        root.setBorder(new EmptyBorder(28, 28, 28, 28));
        setContentPane(root);

        root.add(buildHeader(),  BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
    }

    // ─── Header ──────────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JPanel badge = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        badge.setOpaque(false);

        JLabel dot = new JLabel("●");
        dot.setForeground(PURPLE_LIGHT);
        dot.setFont(new Font("Serif", Font.PLAIN, 22));

        JLabel lineName = new JLabel("LRT LINE 2  /  PURPLE LINE");
        lineName.setForeground(PURPLE_LIGHT);
        lineName.setFont(new Font("SansSerif", Font.BOLD, 11));
        lineName.setAlignmentX(Component.CENTER_ALIGNMENT);

        badge.add(dot);
        badge.add(lineName);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Fare Calculator");
        title.setForeground(TEXT_WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 32));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Antipolo  to  Pier 4  |  " + STATION_NAMES.length + " Stations");
        subtitle.setForeground(TEXT_DIM);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(badge);
        p.add(Box.createVerticalStrut(4));
        p.add(title);
        p.add(Box.createVerticalStrut(4));
        p.add(subtitle);
        p.add(Box.createVerticalStrut(24));

        return p;
    }

    // ─── Center Panel ────────────────────────────────────────────────
    private JPanel buildCenter() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        // Station selectors card
        RoundedPanel card = new RoundedPanel(18, BG_CARD);
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(22, 22, 22, 22));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1.0;

        // FROM
        gc.gridx = 0; gc.gridy = 0; gc.gridwidth = 2;
        card.add(sectionLabel("FROM STATION"), gc);
        gc.gridy = 1;
        fromCombo = styledCombo();
        card.add(fromCombo, gc);

        // Swap button row
        gc.gridy = 2;
        gc.fill = GridBagConstraints.NONE;
        gc.anchor = GridBagConstraints.CENTER;
        gc.insets = new Insets(10, 0, 10, 0);
        JPanel swapRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        swapRow.setOpaque(false);
        swapRow.add(buildSwapButton());
        card.add(swapRow, gc);

        // TO
        gc.gridy = 3;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, 0, 0);
        card.add(sectionLabel("TO STATION"), gc);
        gc.gridy = 4;
        toCombo = styledCombo();
        toCombo.setSelectedIndex(STATION_NAMES.length - 1);
        card.add(toCombo, gc);

        // Calculate button
        gc.gridy = 5;
        gc.insets = new Insets(18, 0, 0, 0);
        card.add(buildCalcButton(), gc);

        p.add(card);
        p.add(Box.createVerticalStrut(16));

        // Result card
        resultPanel = new RoundedPanel(18, new Color(0x120D24));
        resultPanel.setLayout(new GridBagLayout());
        resultPanel.setBorder(new EmptyBorder(22, 22, 22, 22));
        resultPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        resultPanel.setPreferredSize(new Dimension(460, 160));

        showPlaceholder();

        p.add(resultPanel);
        return p;
    }

    private void showPlaceholder() {
        resultPanel.removeAll();
        JLabel hint = new JLabel("Select stations and press Calculate");
        hint.setForeground(TEXT_DIM);
        hint.setFont(new Font("SansSerif", Font.ITALIC, 13));
        resultPanel.add(hint);
        resultPanel.revalidate();
        resultPanel.repaint();
    }

    private void showResult(int from, int to) {
        resultPanel.removeAll();
        resultPanel.setLayout(new GridBagLayout());

        double dist = Math.abs(DISTANCES[to] - DISTANCES[from]);
        int stops = Math.abs(to - from);
        double fare = computeFare(dist);
        double discounted = Math.ceil(fare * 0.80);
        String direction = (to > from) ? "Eastbound >" : "< Westbound";

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1.0;
        gc.gridwidth = 2;

        // Direction tag
        JLabel dirLabel = new JLabel("  " + direction + "  ");
        dirLabel.setForeground(PURPLE_LIGHT);
        dirLabel.setFont(new Font("SansSerif", Font.BOLD, 9));
        dirLabel.setOpaque(true);
        dirLabel.setBackground(new Color(0x3B1A5E));
        dirLabel.setBorder(new EmptyBorder(3, 8, 3, 8));
        JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tagRow.setOpaque(false);
        tagRow.add(dirLabel);
        gc.gridx = 0; gc.gridy = 0;
        resultPanel.add(tagRow, gc);

        // Fare column
        gc.gridy = 1; gc.gridwidth = 1;
        gc.insets = new Insets(10, 0, 0, 0);

        JPanel fareCol = new JPanel();
        fareCol.setOpaque(false);
        fareCol.setLayout(new BoxLayout(fareCol, BoxLayout.Y_AXIS));

        JLabel fareTitle = new JLabel("REGULAR FARE");
        fareTitle.setForeground(TEXT_DIM);
        fareTitle.setFont(new Font("SansSerif", Font.BOLD, 9));

        JLabel fareAmt = new JLabel("P " + String.format("%.0f", fare) + ".00");
        fareAmt.setForeground(ACCENT_GOLD);
        fareAmt.setFont(new Font("Monospaced", Font.BOLD, 34));

        JLabel discLabel = new JLabel("Discounted (PWD/Sr/Student): P " + String.format("%.0f", discounted) + ".00");
        discLabel.setForeground(GREEN_OK);
        discLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));

        fareCol.add(fareTitle);
        fareCol.add(fareAmt);
        fareCol.add(Box.createVerticalStrut(4));
        fareCol.add(discLabel);
        resultPanel.add(fareCol, gc);

        // Stats column
        gc.gridx = 1;
        JPanel statsCol = new JPanel();
        statsCol.setOpaque(false);
        statsCol.setLayout(new BoxLayout(statsCol, BoxLayout.Y_AXIS));

        statsCol.add(statRow("DISTANCE", String.format("%.3f km", dist)));
        statsCol.add(Box.createVerticalStrut(8));
        statsCol.add(statRow("STATIONS", stops + " stop" + (stops != 1 ? "s" : "")));
        statsCol.add(Box.createVerticalStrut(8));
        statsCol.add(statRow("EST. TIME", "~" + (int)(dist * 3.2 + stops * 0.5) + " min"));

        resultPanel.add(statsCol, gc);

        resultPanel.revalidate();
        resultPanel.repaint();
    }

    private JPanel statRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setForeground(TEXT_DIM);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 8));
        JLabel val = new JLabel(value);
        val.setForeground(TEXT_WHITE);
        val.setFont(new Font("SansSerif", Font.BOLD, 11));
        val.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));
        JLabel note = new JLabel("Fares are approximate. Actual fares per LRTA official matrix.");
        note.setForeground(TEXT_DIM);
        note.setFont(new Font("SansSerif", Font.ITALIC, 9));
        p.add(note);
        return p;
    }

    private double computeFare(double km) {
        if (km <= 0) return 0;
        double base = 15.0;
        double extra = 0;
        if (km > 4.0) extra = Math.ceil(km - 4.0);
        double fare = base + extra;
        return Math.min(Math.max(fare, 15), 30);
    }

    private JComboBox<String> styledCombo() {
        String[] items = new String[STATION_NAMES.length];
        for (int i = 0; i < STATION_NAMES.length; i++) {
            items[i] = CODES[i] + "  " + STATION_NAMES[i];
        }
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setBackground(new Color(0x251840));
        cb.setForeground(TEXT_WHITE);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cb.setFocusable(false);
        cb.setBorder(new LineBorder(PURPLE_MID, 1, true));
        cb.setPreferredSize(new Dimension(400, 38));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? PURPLE_DARK : new Color(0x1A1230));
                setForeground(isSelected ? ACCENT_GOLD : TEXT_WHITE);
                setBorder(new EmptyBorder(6, 12, 6, 12));
                setFont(new Font("SansSerif", Font.PLAIN, 12));
                return this;
            }
        });
        return cb;
    }

    private JButton buildCalcButton() {
        JButton btn = new JButton("CALCULATE FARE") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c1 = getModel().isPressed() ? PURPLE_DARK : PURPLE_MID;
                Color c2 = getModel().isPressed() ? PURPLE_MID : PURPLE_LIGHT;
                GradientPaint gp = new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setPreferredSize(new Dimension(400, 44));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onCalculate();
            }
        });
        return btn;
    }

    private JButton buildSwapButton() {
        JButton btn = new JButton("Swap") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? PURPLE_DARK : new Color(0x2E1852));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(PURPLE_LIGHT);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(PURPLE_LIGHT);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setPreferredSize(new Dimension(110, 32));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int f = fromCombo.getSelectedIndex();
                int t = toCombo.getSelectedIndex();
                fromCombo.setSelectedIndex(t);
                toCombo.setSelectedIndex(f);
            }
        });
        return btn;
    }

    private JLabel sectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(PURPLE_LIGHT);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 9));
        lbl.setBorder(new EmptyBorder(0, 2, 4, 0));
        return lbl;
    }

    // ─── Action ──────────────────────────────────────────────────────
    private void onCalculate() {
        int from = fromCombo.getSelectedIndex();
        int to   = toCombo.getSelectedIndex();

        if (from == to) {
            resultPanel.removeAll();
            resultPanel.setLayout(new GridBagLayout());
            JLabel err = new JLabel("  Origin and destination must differ.");
            err.setForeground(RED_ERR);
            err.setFont(new Font("SansSerif", Font.BOLD, 12));
            resultPanel.add(err);
            resultPanel.revalidate();
            resultPanel.repaint();
            return;
        }

        showResult(from, to);
    }

    // ─── Custom Panels ───────────────────────────────────────────────
    static class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(
                    0, 0,           new Color(0x0D0A1A),
                    0, getHeight(), new Color(0x1A0E35));
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Subtle grid overlay
            g2.setColor(new Color(106, 47, 191, 30));
            g2.setStroke(new BasicStroke(0.4f));
            for (int x = 0; x < getWidth(); x += 40)
                g2.drawLine(x, 0, x, getHeight());
            for (int y = 0; y < getHeight(); y += 40)
                g2.drawLine(0, y, getWidth(), y);
        }
    }

    static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;

        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.bg = bg;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.setColor(new Color(106, 47, 191, 80));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ─── Main ────────────────────────────────────────────────────────
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }

        SwingUtilities.invokeLater(Main::new);
    }
}