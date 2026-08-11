import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

public class Main extends JFrame {

    private static final String[] STATION_NAMES = {
            "Antipolo",
            "Marikina",
            "Santolan",
            "Katipunan",
            "Anonas",
            "Araneta Center-Cubao",
            "Betty Go-Belmonte",
            "Gilmore",
            "J. Ruiz",
            "V. Mapa",
            "Pureza",
            "Legarda",
            "Recto (Doroteo Jose)"
    };

    private static final String[] CODES = {
            "PL13","PL12","PL11","PL10","PL09",
            "PL08","PL07","PL06","PL05","PL04",
            "PL03","PL02","PL01"
    };

    // Official LRTA-2 Single Journey fare matrix, effective August 2, 2023.
    // Indices match STATION_NAMES (0 = Antipolo ... 12 = Recto). Symmetric by design.
    private static final int[][] FARE_MATRIX = {
            {0, 20, 20, 25, 25, 25, 25, 30, 30, 30, 30, 35, 35}, // Antipolo
            {20, 0, 15, 20, 20, 25, 25, 25, 25, 30, 30, 30, 35}, // Marikina
            {20, 15, 0, 20, 20, 20, 20, 25, 25, 25, 30, 30, 30}, // Santolan
            {25, 20, 20, 0, 15, 20, 20, 20, 20, 25, 25, 25, 30}, // Katipunan
            {25, 20, 20, 15, 0, 15, 20, 20, 20, 20, 25, 25, 25}, // Anonas
            {25, 25, 20, 20, 15, 0, 15, 20, 20, 20, 20, 25, 25}, // Araneta Center-Cubao
            {25, 25, 20, 20, 20, 15, 0, 15, 20, 20, 20, 25, 25}, // Betty Go-Belmonte
            {30, 25, 25, 20, 20, 20, 15, 0, 15, 20, 20, 20, 25}, // Gilmore
            {30, 25, 25, 20, 20, 20, 20, 15, 0, 15, 20, 20, 20}, // J. Ruiz
            {30, 30, 25, 25, 20, 20, 20, 20, 15, 0, 15, 20, 20}, // V. Mapa
            {30, 30, 30, 25, 25, 20, 20, 20, 20, 15, 0, 15, 20}, // Pureza
            {35, 30, 30, 25, 25, 25, 25, 20, 20, 20, 15, 0, 15}, // Legarda
            {35, 35, 30, 30, 25, 25, 25, 25, 20, 20, 20, 15, 0}  // Recto
    };

    // ---- Design tokens -------------------------------------------------

    private static final Color BG_TOP          = new Color(0x0E0A1C);
    private static final Color BG_BOTTOM        = new Color(0x1C1136);
    private static final Color CARD_BG          = new Color(0x1A1330);
    private static final Color SURFACE_ELEVATED = new Color(0x241A46);
    private static final Color RESULT_BG        = new Color(0x140D26);
    private static final Color BORDER_GLOW      = new Color(124, 58, 237, 90);

    private static final Color PURPLE_DARK      = new Color(0x33206B);
    private static final Color PURPLE_MID       = new Color(0x7C3AED);
    private static final Color PURPLE_LIGHT     = new Color(0xB49CFF);
    private static final Color CHIP_BG          = new Color(0x271A4A);

    private static final Color ACCENT_GOLD      = new Color(0xF7C948);

    private static final Color TEXT_WHITE       = new Color(0xF6F3FF);
    private static final Color TEXT_DIM         = new Color(0xA79CC9);
    private static final Color TEXT_FAINT       = new Color(0x746A93);

    private static final Color GREEN_OK         = new Color(0x3ADD97);
    private static final Color RED_ERR          = new Color(0xFF6E85);

    // ---- Transaction state ----------------------------------------------

    private int originIndex = -1;
    private int destIndex = -1;
    private boolean discountedFare = false;
    private double fareDue = 0;
    private double amountInserted = 0;
    private double changeDue = 0;

    // ---- Screen plumbing --------------------------------------------------

    private CardLayout cardLayout;
    private JPanel cardHost;
    private JPanel destScreen;
    private JPanel fareTypeScreen;
    private JPanel paymentScreen;
    private JPanel ticketScreen;
    private JLabel processingLabel;
    private JLabel stepIndicatorLabel;
    private Timer dispensingTimer;

    public Main() {
        setTitle("LRT Line 2 \u00B7 Ticket Vending Machine");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        initUI();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void initUI() {
        JPanel root = new GradientPanel();
        root.setLayout(new BorderLayout());
        root.setPreferredSize(new Dimension(560, 760));
        root.setBorder(new EmptyBorder(28, 28, 20, 28));
        setContentPane(root);

        root.add(buildPersistentHeader(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        cardHost = new JPanel(cardLayout);
        cardHost.setOpaque(false);

        JPanel homeScreen = buildHomeScreen();
        JPanel originScreen = buildOriginScreen();
        JPanel dispensingScreen = buildDispensingScreen();

        destScreen = new JPanel();
        destScreen.setOpaque(false);
        fareTypeScreen = new JPanel();
        fareTypeScreen.setOpaque(false);
        paymentScreen = new JPanel();
        paymentScreen.setOpaque(false);
        ticketScreen = new JPanel();
        ticketScreen.setOpaque(false);

        cardHost.add(homeScreen, "HOME");
        cardHost.add(originScreen, "ORIGIN");
        cardHost.add(destScreen, "DEST");
        cardHost.add(fareTypeScreen, "FARE_TYPE");
        cardHost.add(paymentScreen, "PAYMENT");
        cardHost.add(dispensingScreen, "DISPENSING");
        cardHost.add(ticketScreen, "TICKET");

        root.add(cardHost, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        cardLayout.show(cardHost, "HOME");
    }

    // ---- Persistent chrome --------------------------------------------

    private JPanel buildPersistentHeader() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel badge = buildChip("\u25CF  LRT LINE 2  \u00B7  PURPLE LINE", PURPLE_LIGHT, CHIP_BG);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Ticket Vending Machine");
        title.setForeground(TEXT_WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        stepIndicatorLabel = new JLabel(" ");
        stepIndicatorLabel.setForeground(TEXT_DIM);
        stepIndicatorLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        stepIndicatorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(badge);
        p.add(Box.createVerticalStrut(10));
        p.add(title);
        p.add(Box.createVerticalStrut(4));
        p.add(stepIndicatorLabel);
        p.add(Box.createVerticalStrut(18));

        return p;
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        JLabel note = new JLabel("Please take your card and change before leaving.");
        note.setForeground(TEXT_FAINT);
        note.setFont(new Font("SansSerif", Font.PLAIN, 10));
        p.add(note);
        return p;
    }

    // ---- Screen: Home ----------------------------------------------------

    private JPanel buildHomeScreen() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Welcome");
        title.setForeground(TEXT_WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 26));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("<html><div style='text-align:center;'>Select your destination, choose a fare type,<br>"
                + "and pay to receive your single-journey card.</div></html>");
        subtitle.setForeground(TEXT_DIM);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);

        JButton startBtn = buildPrimaryButton("TAP TO BEGIN  \u203A");
        startBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        startBtn.setPreferredSize(new Dimension(260, 52));
        startBtn.setMaximumSize(new Dimension(260, 52));
        startBtn.addActionListener(e -> {
            resetTransaction();
            goTo("ORIGIN", "Step 1 of 4 \u2014 Select Your Station");
        });

        inner.add(title);
        inner.add(Box.createVerticalStrut(10));
        inner.add(subtitle);
        inner.add(Box.createVerticalStrut(32));
        inner.add(startBtn);

        p.add(inner);
        return p;
    }

    // ---- Screen: Origin ----------------------------------------------------

    private JPanel buildOriginScreen() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BorderLayout());

        JLabel heading = new JLabel("Select Your Current Station");
        heading.setForeground(TEXT_WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        JPanel headRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headRow.setOpaque(false);
        headRow.add(heading);
        headRow.setBorder(new EmptyBorder(0, 0, 12, 0));

        ScrollableListPanel list = new ScrollableListPanel();
        for (int i = 0; i < STATION_NAMES.length; i++) {
            final int idx = i;
            JButton item = buildStationButton(i);
            item.addActionListener(e -> {
                originIndex = idx;
                refreshDestScreen();
                goTo("DEST", "Step 2 of 4 \u2014 Select Your Destination");
            });
            list.add(item);
            list.add(Box.createVerticalStrut(8));
        }

        p.add(headRow, BorderLayout.NORTH);
        p.add(wrapScroll(list), BorderLayout.CENTER);
        return p;
    }

    // ---- Screen: Destination (rebuilt each time origin changes) --------

    private void refreshDestScreen() {
        destScreen.removeAll();
        destScreen.setLayout(new BorderLayout());

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JButton back = buildTextLink("\u2039  Home", () -> {
            resetTransaction();
            goTo("HOME", " ");
        });
        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.setOpaque(false);
        backRow.add(back);

        JLabel fromChip = buildChip("FROM:  " + STATION_NAMES[originIndex].toUpperCase(), PURPLE_LIGHT, CHIP_BG);
        JPanel fromRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        fromRow.setOpaque(false);
        fromRow.add(fromChip);

        JLabel heading = new JLabel("Select Your Destination");
        heading.setForeground(TEXT_WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        JPanel headRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headRow.setOpaque(false);
        headRow.add(heading);

        top.add(backRow);
        top.add(Box.createVerticalStrut(10));
        top.add(fromRow);
        top.add(Box.createVerticalStrut(8));
        top.add(headRow);
        top.add(Box.createVerticalStrut(12));

        ScrollableListPanel list = new ScrollableListPanel();
        for (int i = 0; i < STATION_NAMES.length; i++) {
            if (i == originIndex) continue;
            final int idx = i;
            JButton item = buildStationButton(i);
            item.addActionListener(e -> {
                destIndex = idx;
                refreshFareTypeScreen();
                goTo("FARE_TYPE", "Step 3 of 4 \u2014 Choose Fare Type");
            });
            list.add(item);
            list.add(Box.createVerticalStrut(8));
        }

        destScreen.add(top, BorderLayout.NORTH);
        destScreen.add(wrapScroll(list), BorderLayout.CENTER);
        destScreen.revalidate();
        destScreen.repaint();
    }

    // ---- Screen: Fare type (rebuilt each time destination changes) -----

    private void refreshFareTypeScreen() {
        fareTypeScreen.removeAll();
        fareTypeScreen.setLayout(new BorderLayout());

        double regular = FARE_MATRIX[originIndex][destIndex];
        double discounted = Math.ceil(regular * 0.50);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JButton back = buildTextLink("\u2039  Back", () ->
                goTo("DEST", "Step 2 of 4 \u2014 Select Your Destination"));
        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.setOpaque(false);
        backRow.add(back);

        JLabel tripChip = buildChip(STATION_NAMES[originIndex] + "   \u2192   " + STATION_NAMES[destIndex],
                PURPLE_LIGHT, CHIP_BG);
        JPanel tripRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tripRow.setOpaque(false);
        tripRow.add(tripChip);

        JLabel heading = new JLabel("Choose Fare Type");
        heading.setForeground(TEXT_WHITE);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        JPanel headRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headRow.setOpaque(false);
        headRow.add(heading);

        top.add(backRow);
        top.add(Box.createVerticalStrut(10));
        top.add(tripRow);
        top.add(Box.createVerticalStrut(8));
        top.add(headRow);
        top.add(Box.createVerticalStrut(16));

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        JButton regularCard = buildFareOptionButton("Regular Fare",
                "\u20B1 " + String.format("%.0f", regular) + ".00",
                "Standard fare for commuters.");
        regularCard.addActionListener(e -> {
            discountedFare = false;
            fareDue = regular;
            amountInserted = 0;
            refreshPaymentScreen();
            goTo("PAYMENT", "Step 4 of 4 \u2014 Insert Payment");
        });

        JButton discountCard = buildFareOptionButton("Discounted Fare",
                "\u20B1 " + String.format("%.0f", discounted) + ".00",
                "PWD, Senior Citizen, or Student \u2014 50% off.");
        discountCard.addActionListener(e -> {
            discountedFare = true;
            fareDue = discounted;
            amountInserted = 0;
            refreshPaymentScreen();
            goTo("PAYMENT", "Step 4 of 4 \u2014 Insert Payment");
        });

        options.add(regularCard);
        options.add(Box.createVerticalStrut(12));
        options.add(discountCard);

        fareTypeScreen.add(top, BorderLayout.NORTH);
        fareTypeScreen.add(options, BorderLayout.CENTER);
        fareTypeScreen.revalidate();
        fareTypeScreen.repaint();
    }

    // ---- Screen: Payment (rebuilt on every denomination tap) -----------

    private void refreshPaymentScreen() {
        paymentScreen.removeAll();
        paymentScreen.setLayout(new BorderLayout());

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JButton cancel = buildTextLink("Cancel Transaction", () -> {
            resetTransaction();
            goTo("HOME", " ");
        });
        cancel.setForeground(RED_ERR);
        JPanel cancelRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        cancelRow.setOpaque(false);
        cancelRow.add(cancel);

        String fareTypeText = discountedFare ? "DISCOUNTED" : "REGULAR";
        JLabel tripChip = buildChip(STATION_NAMES[originIndex] + "  \u2192  " + STATION_NAMES[destIndex]
                + "   \u00B7   " + fareTypeText, PURPLE_LIGHT, CHIP_BG);
        JPanel tripRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tripRow.setOpaque(false);
        tripRow.add(tripChip);

        top.add(cancelRow);
        top.add(Box.createVerticalStrut(10));
        top.add(tripRow);
        top.add(Box.createVerticalStrut(14));

        RoundedPanel summary = new RoundedPanel(16, RESULT_BG);
        summary.setLayout(new GridBagLayout());
        summary.setBorder(new EmptyBorder(16, 18, 16, 18));
        summary.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        double balance = Math.max(fareDue - amountInserted, 0);

        GridBagConstraints sgc = new GridBagConstraints();
        sgc.fill = GridBagConstraints.HORIZONTAL;
        sgc.weightx = 1.0;
        sgc.gridx = 0; sgc.gridy = 0;
        summary.add(statRow("FARE DUE", "\u20B1 " + String.format("%.2f", fareDue)), sgc);
        sgc.gridy = 1; sgc.insets = new Insets(6, 0, 0, 0);
        summary.add(statRow("AMOUNT INSERTED", "\u20B1 " + String.format("%.2f", amountInserted)), sgc);
        sgc.gridy = 2;
        summary.add(statRow("BALANCE DUE", "\u20B1 " + String.format("%.2f", balance)), sgc);

        top.add(summary);
        top.add(Box.createVerticalStrut(16));

        JLabel insertLabel = new JLabel("INSERT BILLS / COINS");
        insertLabel.setForeground(TEXT_DIM);
        insertLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        JPanel insertRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        insertRow.setOpaque(false);
        insertRow.add(insertLabel);
        top.add(insertRow);
        top.add(Box.createVerticalStrut(8));

        JPanel denomGrid = new JPanel(new GridLayout(1, 5, 10, 10));
        denomGrid.setOpaque(false);
        int[] denoms = {1, 5, 10, 20, 50};
        for (int d : denoms) {
            JButton denomBtn = buildDenomButton(d);
            denomBtn.addActionListener(e -> {
                amountInserted += d;
                if (amountInserted >= fareDue) {
                    changeDue = amountInserted - fareDue;
                    startDispensing();
                } else {
                    refreshPaymentScreen();
                }
            });
            denomGrid.add(denomBtn);
        }

        paymentScreen.add(top, BorderLayout.NORTH);
        paymentScreen.add(denomGrid, BorderLayout.CENTER);
        paymentScreen.revalidate();
        paymentScreen.repaint();
    }

    // ---- Screen: Dispensing (static, animated label) --------------------

    private JPanel buildDispensingScreen() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        processingLabel = new JLabel("Printing your ticket");
        processingLabel.setForeground(TEXT_WHITE);
        processingLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        processingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel note = new JLabel("Please wait \u2014 do not remove your payment.");
        note.setForeground(TEXT_DIM);
        note.setFont(new Font("SansSerif", Font.PLAIN, 11));
        note.setAlignmentX(Component.CENTER_ALIGNMENT);

        inner.add(processingLabel);
        inner.add(Box.createVerticalStrut(8));
        inner.add(note);

        p.add(inner);
        return p;
    }

    private void startDispensing() {
        processingLabel.setText("Printing your ticket");
        goTo("DISPENSING", "Processing");

        if (dispensingTimer != null && dispensingTimer.isRunning()) {
            dispensingTimer.stop();
        }
        final int[] tick = {0};
        dispensingTimer = new Timer(350, e -> {
            tick[0] = (tick[0] + 1) % 4;
            StringBuilder sb = new StringBuilder("Printing your ticket");
            for (int i = 0; i < tick[0]; i++) sb.append('.');
            processingLabel.setText(sb.toString());
        });
        dispensingTimer.start();

        Timer finish = new Timer(1800, e -> {
            dispensingTimer.stop();
            refreshTicketScreen();
            goTo("TICKET", "Ticket Issued");
        });
        finish.setRepeats(false);
        finish.start();
    }

    // ---- Screen: Ticket (rebuilt after each dispense) -------------------

    private void refreshTicketScreen() {
        ticketScreen.removeAll();
        ticketScreen.setLayout(new GridBagLayout());

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel successChip = buildChip("\u2713  TICKET ISSUED", new Color(0x0E0A1C), GREEN_OK);
        successChip.setAlignmentX(Component.CENTER_ALIGNMENT);

        RoundedPanel card = new RoundedPanel(18, SURFACE_ELEVATED);
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(20, 20, 20, 20));
        card.setPreferredSize(new Dimension(380, 190));
        card.setMaximumSize(new Dimension(380, 190));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel cardInner = new JPanel();
        cardInner.setOpaque(false);
        cardInner.setLayout(new BoxLayout(cardInner, BoxLayout.Y_AXIS));

        JLabel cardBrand = new JLabel("LRT LINE 2  \u00B7  SINGLE JOURNEY CARD");
        cardBrand.setForeground(PURPLE_LIGHT);
        cardBrand.setFont(new Font("SansSerif", Font.BOLD, 10));

        JLabel route = new JLabel(STATION_NAMES[originIndex] + "  \u2192  " + STATION_NAMES[destIndex]);
        route.setForeground(TEXT_WHITE);
        route.setFont(new Font("SansSerif", Font.BOLD, 16));

        String serial = String.format("LRT2-%06d", new Random().nextInt(999999));
        String timestamp = new SimpleDateFormat("MMM dd, yyyy \u00B7 hh:mm a").format(new Date());

        JLabel serialLabel = new JLabel(serial);
        serialLabel.setForeground(TEXT_DIM);
        serialLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));

        JLabel timeLabel = new JLabel(timestamp);
        timeLabel.setForeground(TEXT_DIM);
        timeLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));

        cardInner.add(cardBrand);
        cardInner.add(Box.createVerticalStrut(12));
        cardInner.add(route);
        cardInner.add(Box.createVerticalStrut(8));
        cardInner.add(serialLabel);
        cardInner.add(Box.createVerticalStrut(2));
        cardInner.add(timeLabel);

        card.add(cardInner);

        RoundedPanel breakdown = new RoundedPanel(16, RESULT_BG);
        breakdown.setLayout(new GridBagLayout());
        breakdown.setBorder(new EmptyBorder(16, 18, 16, 18));
        breakdown.setAlignmentX(Component.CENTER_ALIGNMENT);
        breakdown.setMaximumSize(new Dimension(380, 150));

        GridBagConstraints bgc = new GridBagConstraints();
        bgc.fill = GridBagConstraints.HORIZONTAL;
        bgc.weightx = 1.0;
        bgc.gridx = 0; bgc.gridy = 0;
        breakdown.add(statRow("FARE PAID", "\u20B1 " + String.format("%.2f", fareDue)), bgc);
        bgc.gridy = 1; bgc.insets = new Insets(6, 0, 0, 0);
        breakdown.add(statRow("AMOUNT TENDERED", "\u20B1 " + String.format("%.2f", amountInserted)), bgc);
        bgc.gridy = 2;
        breakdown.add(statRow("CHANGE", "\u20B1 " + String.format("%.2f", changeDue)), bgc);

        JButton newTxn = buildPrimaryButton("NEW TRANSACTION");
        newTxn.setAlignmentX(Component.CENTER_ALIGNMENT);
        newTxn.setPreferredSize(new Dimension(240, 46));
        newTxn.setMaximumSize(new Dimension(240, 46));
        newTxn.addActionListener(e -> {
            resetTransaction();
            goTo("HOME", " ");
        });

        inner.add(successChip);
        inner.add(Box.createVerticalStrut(16));
        inner.add(card);
        inner.add(Box.createVerticalStrut(14));
        inner.add(breakdown);
        inner.add(Box.createVerticalStrut(20));
        inner.add(newTxn);

        ticketScreen.add(inner);
        ticketScreen.revalidate();
        ticketScreen.repaint();
    }

    // ---- State / navigation helpers --------------------------------------

    private void resetTransaction() {
        originIndex = -1;
        destIndex = -1;
        discountedFare = false;
        fareDue = 0;
        amountInserted = 0;
        changeDue = 0;
    }

    private void goTo(String name, String stepText) {
        if (stepIndicatorLabel != null) {
            stepIndicatorLabel.setText(stepText);
        }
        cardLayout.show(cardHost, name);
    }

    // ---- Reusable component builders --------------------------------------

    private JScrollPane wrapScroll(JPanel content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getVerticalScrollBar().setUI(new ThemedScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        return scroll;
    }

    private String hex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    private JButton buildStationButton(int i) {
        String html = "<html><font color='" + hex(PURPLE_LIGHT) + "'>" + CODES[i] + "</font>&nbsp;&nbsp;&nbsp;"
                + "<font color='" + hex(TEXT_WHITE) + "'>" + STATION_NAMES[i] + "</font></html>";
        JButton btn = new JButton(html) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean pressed = getModel().isPressed();
                g2.setColor(pressed ? PURPLE_DARK : (hover ? SURFACE_ELEVATED : CARD_BG));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(hover ? PURPLE_MID : BORDER_GLOW);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(12, 16, 12, 16));
        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton buildFareOptionButton(String title, String amount, String desc) {
        String html = "<html><div style='width:380px;'>"
                + "<span style='color:" + hex(TEXT_WHITE) + ";font-weight:bold;font-size:13px;'>" + title + "</span>"
                + "<br><span style='color:" + hex(ACCENT_GOLD) + ";font-weight:bold;font-size:20px;'>" + amount + "</span>"
                + "<br><span style='color:" + hex(TEXT_DIM) + ";font-size:10px;'>" + desc + "</span>"
                + "</div></html>";
        JButton btn = new JButton(html) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean pressed = getModel().isPressed();
                g2.setColor(pressed ? PURPLE_DARK : (hover ? SURFACE_ELEVATED : CARD_BG));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(hover ? PURPLE_MID : BORDER_GLOW);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(14, 16, 14, 16));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton buildDenomButton(int value) {
        JButton btn = new JButton("\u20B1" + value) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean pressed = getModel().isPressed();
                g2.setColor(pressed ? PURPLE_DARK : (hover ? PURPLE_MID : CARD_BG));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(hover ? ACCENT_GOLD : BORDER_GLOW);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(TEXT_WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton buildPrimaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pressed = getModel().isPressed();
                boolean hover = getModel().isRollover();
                Color c1 = pressed ? PURPLE_DARK : (hover ? PURPLE_MID.brighter() : PURPLE_MID);
                Color c2 = pressed ? PURPLE_MID : (hover ? PURPLE_LIGHT.brighter() : PURPLE_LIGHT);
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
        btn.setRolloverEnabled(true);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton buildTextLink(String text, Runnable action) {
        JButton btn = new JButton(text);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(PURPLE_LIGHT);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(4, 0, 4, 0));
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private JLabel buildChip(String text, Color fg, Color bg) {
        JLabel chip = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        chip.setOpaque(false);
        chip.setBackground(bg);
        chip.setForeground(fg);
        chip.setFont(new Font("SansSerif", Font.BOLD, 10));
        chip.setHorizontalAlignment(SwingConstants.CENTER);
        chip.setBorder(new EmptyBorder(6, 14, 6, 14));
        return chip;
    }

    private JPanel statRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setForeground(TEXT_DIM);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 9));
        JLabel val = new JLabel(value);
        val.setForeground(TEXT_WHITE);
        val.setFont(new Font("SansSerif", Font.BOLD, 12));
        val.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    // ---- Support classes --------------------------------------------------

    /** A vertical BoxLayout panel that stretches to fill the width of its JScrollPane viewport. */
    static class ScrollableListPanel extends JPanel implements Scrollable {
        ScrollableListPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 160;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    static class ThemedScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(CARD_BG);
            g2.fillRoundRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !c.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(PURPLE_MID);
            g2.fillRoundRect(thumbBounds.x + 1, thumbBounds.y, thumbBounds.width - 2, thumbBounds.height, 8, 8);
            g2.dispose();
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }
    }

    static class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(
                    0, 0,           BG_TOP,
                    0, getHeight(), BG_BOTTOM);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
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
            g2.setColor(BORDER_GLOW);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }

        SwingUtilities.invokeLater(Main::new);
    }
}