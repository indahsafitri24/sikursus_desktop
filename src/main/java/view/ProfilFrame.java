package view;

import dao.UserDAO;
import model.User;
import model.UserProfile;
import util.ImageUtil;
import util.UserSession;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

public class ProfilFrame extends JFrame {

    private final UserDAO dao = new UserDAO();

    private UserProfile current;

    private byte[] pendingFoto;
    private boolean fotoChanged = false;

    private JTextField txtUsername, txtRole, txtStatus;
    private JTextField txtNama, txtEmail, txtNoHp;
    private JPasswordField pwdLama, pwdBaru, pwdKonfirmasi;
    private JCheckBox chkTampil;

    private PhotoPanel photoPanel;

    private JButton btnPilihFoto, btnHapusFoto;
    private JButton btnSimpan, btnResetProfil;
    private JButton btnGantiPassword, btnKosongkan;

    private JPanel mainContent;

    // ================= WARNA =================

    private final Color BG = new Color(250, 246, 238);
    private final Color WHITE = new Color(255, 252, 246);

    private final Color BROWN = new Color(121, 85, 61);
    private final Color BROWN_DARK = new Color(91, 61, 43);
    private final Color BROWN_LIGHT = new Color(157, 119, 91);

    private final Color CREAM = new Color(255, 243, 223);

    private final Color TEXT = new Color(75, 61, 51);
    private final Color MUTED = new Color(130, 112, 96);
    private final Color PLACEHOLDER = new Color(184, 165, 145);

    private final Color BORDER = new Color(226, 213, 194);
    private final Color FIELD_BG = new Color(251, 248, 242);
    private final Color FIELD_LOCKED = new Color(240, 232, 219);

    private final Color BTN_BLUE = new Color(145, 105, 76);
    private final Color BTN_RED = new Color(165, 91, 76);
    private final Color BTN_GRAY = new Color(137, 119, 102);
    private final Color BTN_GREEN = new Color(112, 132, 99);

    private final Color DISABLED_BROWN = new Color(205, 181, 157);

    private final int FONT_NORMAL = 12;
    private final int FONT_SMALL = 11;
    private final int FONT_TITLE = 20;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern HP_PATTERN =
            Pattern.compile("^\\+?[0-9]{8,15}$");

    private static final long MAX_FOTO_BYTES = 5L * 1024 * 1024;

    // ================= FONT POPPINS =================

    private static Font poppinsRegular;
    private static Font poppinsBold;

    static {
        loadFonts();
    }

    private static void loadFonts() {

        try {

            URL regularURL = ProfilFrame.class.getResource(
                    "/fonts/Poppins-Regular.ttf"
            );

            URL boldURL = ProfilFrame.class.getResource(
                    "/fonts/Poppins-Bold.ttf"
            );

            GraphicsEnvironment ge =
                    GraphicsEnvironment.getLocalGraphicsEnvironment();

            if (regularURL != null) {
                try (InputStream in = regularURL.openStream()) {
                    poppinsRegular = Font.createFont(
                            Font.TRUETYPE_FONT, in
                    );
                    ge.registerFont(poppinsRegular);
                }
            }

            if (boldURL != null) {
                try (InputStream in = boldURL.openStream()) {
                    poppinsBold = Font.createFont(
                            Font.TRUETYPE_FONT, in
                    );
                    ge.registerFont(poppinsBold);
                }
            }

        } catch (Exception ex) {

            System.out.println(
                    "Font Poppins gagal dimuat: " + ex.getMessage()
            );
        }
    }

    private Font appFont(int style, int size) {

        if (style == Font.BOLD && poppinsBold != null) {
            return poppinsBold.deriveFont((float) size);
        }

        if (style != Font.BOLD && poppinsRegular != null) {
            return poppinsRegular.deriveFont((float) size);
        }

        return new Font("Segoe UI", style, size);
    }

    // ================= CONSTRUCTOR =================

    public ProfilFrame() {

        setTitle("Profil Saya - SIKURSUS Desktop");

        setSize(1180, 780);
        setMinimumSize(new Dimension(1000, 720));

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        createHeader();
        createMainContent();
        createLeftCard();
        createRightColumn();

        loadProfile();
    }

    // ================= PANEL BERSUDUT MEMBULAT =================

    private class RoundedPanel extends JPanel {

        RoundedPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(WHITE);
            g2.fillRoundRect(
                    0, 0, getWidth() - 1, getHeight() - 1, 18, 18
            );

            g2.setColor(BORDER);
            g2.drawRoundRect(
                    0, 0, getWidth() - 1, getHeight() - 1, 18, 18
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    // ================= INPUT TEKS =================

    private class InputField extends JTextField {

        private final String hint;
        private final boolean locked;

        InputField(String hint, boolean locked) {

            this.hint = hint;
            this.locked = locked;

            setOpaque(false);
            setForeground(locked ? MUTED : TEXT);
            setCaretColor(BROWN);

            setBorder(new EmptyBorder(6, 13, 6, 13));

            setPreferredSize(new Dimension(200, 38));

            if (locked) {
                setEditable(false);
                setFocusable(false);
            }

            addFocusListener(new FocusAdapter() {

                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(locked ? FIELD_LOCKED : FIELD_BG);
            g2.fillRoundRect(
                    0, 0, getWidth(), getHeight(), 12, 12
            );

            g2.dispose();

            super.paintComponent(g);

            Graphics2D g3 = (Graphics2D) g.create();

            g3.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g3.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            if (isFocusOwner()) {

                g3.setColor(BROWN_LIGHT);
                g3.setStroke(new BasicStroke(2f));
                g3.drawRoundRect(
                        1, 1, getWidth() - 3, getHeight() - 3, 12, 12
                );

            } else {

                g3.setColor(BORDER);
                g3.setStroke(new BasicStroke(1f));
                g3.drawRoundRect(
                        0, 0, getWidth() - 1, getHeight() - 1, 12, 12
                );
            }

            if (getText().isEmpty() && hint != null) {

                g3.setFont(appFont(Font.PLAIN, FONT_SMALL));
                g3.setColor(PLACEHOLDER);

                FontMetrics fm = g3.getFontMetrics();

                int x = getInsets().left;
                int y = (getHeight() - fm.getHeight()) / 2
                        + fm.getAscent();

                g3.drawString(hint, x, y);
            }

            g3.dispose();
        }
    }

    // ================= INPUT PASSWORD =================

    private class InputPassword extends JPasswordField {

        private final String hint;

        InputPassword(String hint) {

            this.hint = hint;

            setOpaque(false);
            setForeground(TEXT);
            setCaretColor(BROWN);

            setBorder(new EmptyBorder(6, 13, 6, 13));

            setPreferredSize(new Dimension(200, 38));

            addFocusListener(new FocusAdapter() {

                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(FIELD_BG);
            g2.fillRoundRect(
                    0, 0, getWidth(), getHeight(), 12, 12
            );

            g2.dispose();

            super.paintComponent(g);

            Graphics2D g3 = (Graphics2D) g.create();

            g3.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g3.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            if (isFocusOwner()) {

                g3.setColor(BROWN_LIGHT);
                g3.setStroke(new BasicStroke(2f));
                g3.drawRoundRect(
                        1, 1, getWidth() - 3, getHeight() - 3, 12, 12
                );

            } else {

                g3.setColor(BORDER);
                g3.setStroke(new BasicStroke(1f));
                g3.drawRoundRect(
                        0, 0, getWidth() - 1, getHeight() - 1, 12, 12
                );
            }

            if (getPassword().length == 0 && hint != null) {

                g3.setFont(appFont(Font.PLAIN, FONT_SMALL));
                g3.setColor(PLACEHOLDER);

                FontMetrics fm = g3.getFontMetrics();

                int x = getInsets().left;
                int y = (getHeight() - fm.getHeight()) / 2
                        + fm.getAscent();

                g3.drawString(hint, x, y);
            }

            g3.dispose();
        }
    }

    // ================= FOTO PROFIL (BULAT) =================

    private class PhotoPanel extends JPanel {

        private BufferedImage image;
        private String initial = "?";

        PhotoPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(160, 160));
            setMinimumSize(new Dimension(160, 160));
            setMaximumSize(new Dimension(160, 160));
        }

        void setPhoto(BufferedImage img, String initial) {
            this.image = img;
            this.initial = (initial == null || initial.isEmpty()) ? "?" : initial;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            int d = Math.min(getWidth(), getHeight()) - 8;
            int x = (getWidth() - d) / 2;
            int y = (getHeight() - d) / 2;

            g2.setColor(BORDER);
            g2.fillOval(x - 4, y - 4, d + 8, d + 8);

            if (image != null) {

                Shape oldClip = g2.getClip();

                g2.setClip(new Ellipse2D.Float(x, y, d, d));
                g2.drawImage(image, x, y, d, d, null);
                g2.setClip(oldClip);

                g2.setColor(BORDER);
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(x, y, d, d);

            } else {

                g2.setPaint(
                        new GradientPaint(
                                x, y, BROWN_LIGHT,
                                x + d, y + d, BROWN_DARK
                        )
                );

                g2.fillOval(x, y, d, d);

                g2.setFont(appFont(Font.BOLD, 56));
                g2.setColor(CREAM);

                FontMetrics fm = g2.getFontMetrics();

                int tx = x + (d - fm.stringWidth(initial)) / 2;
                int ty = y + (d - fm.getHeight()) / 2 + fm.getAscent();

                g2.drawString(initial, tx, ty);
            }

            g2.dispose();
        }
    }

    // ================= BUTTON =================

    private JButton createButton(String text, Color color, int width) {

        JButton button = new JButton(text) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setRenderingHint(
                        RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                );

                Color backgroundColor;
                Color textColor;

                if (!isEnabled()) {

                    backgroundColor = DISABLED_BROWN;
                    textColor = new Color(91, 61, 43);

                } else {

                    backgroundColor = getBackground();
                    textColor = Color.WHITE;
                }

                g2.setColor(backgroundColor);

                g2.fillRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        12, 12
                );

                g2.setColor(backgroundColor.darker());

                g2.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        12, 12
                );

                g2.setFont(getFont());
                g2.setColor(textColor);

                FontMetrics fm = g2.getFontMetrics();

                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2
                        + fm.getAscent();

                g2.drawString(getText(), x, y);

                g2.dispose();
            }
        };

        button.setFont(
                appFont(Font.BOLD, FONT_SMALL)
        );

        button.setForeground(Color.WHITE);
        button.setBackground(color);

        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);

        button.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );

        button.setPreferredSize(
                new Dimension(width, 38)
        );

        button.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {

                if (button.isEnabled()) {
                    button.setBackground(color.brighter());
                    button.repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {

                button.setBackground(color);
                button.repaint();
            }
        });

        return button;
    }

    // ================= HEADER =================

    private void createHeader() {

        JPanel header = new JPanel(new BorderLayout());

        header.setBackground(BROWN_DARK);
        header.setPreferredSize(new Dimension(100, 104));

        header.setBorder(
                BorderFactory.createCompoundBorder(
                        new MatteBorder(0, 0, 3, 0, BROWN_LIGHT),
                        new EmptyBorder(12, 28, 9, 28)
                )
        );

        JPanel textBox = new JPanel();

        textBox.setOpaque(false);

        textBox.setLayout(
                new BoxLayout(textBox, BoxLayout.Y_AXIS)
        );

        JLabel title = new JLabel("PROFIL SAYA");

        title.setFont(appFont(Font.BOLD, FONT_TITLE));
        title.setForeground(CREAM);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Kelola data profil, foto, dan password akun yang sedang login."
        );

        subtitle.setFont(appFont(Font.PLAIN, FONT_SMALL));
        subtitle.setForeground(new Color(230, 214, 195));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        textBox.add(Box.createVerticalGlue());
        textBox.add(title);
        textBox.add(Box.createVerticalStrut(2));
        textBox.add(subtitle);
        textBox.add(Box.createVerticalGlue());

        header.add(textBox, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
    }

    // ================= MAIN CONTENT =================

    private void createMainContent() {

        mainContent = new JPanel(new GridBagLayout());

        mainContent.setBackground(BG);

        mainContent.setBorder(
                new EmptyBorder(18, 24, 22, 24)
        );

        JScrollPane scroll = new JScrollPane(mainContent);

        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, BorderLayout.CENTER);
    }

    // ================= HEADING KARTU =================

    private JPanel heading(String title, String desc) {

        JLabel lblTitle = new JLabel(title);

        lblTitle.setFont(appFont(Font.BOLD, 15));
        lblTitle.setForeground(BROWN_DARK);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblDesc = new JLabel(desc);

        lblDesc.setFont(appFont(Font.PLAIN, FONT_SMALL));
        lblDesc.setForeground(MUTED);
        lblDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel line = new JPanel();

        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(10, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new JPanel();

        box.setOpaque(false);

        box.setLayout(
                new BoxLayout(box, BoxLayout.Y_AXIS)
        );

        box.add(lblTitle);
        box.add(Box.createVerticalStrut(2));
        box.add(lblDesc);
        box.add(Box.createVerticalStrut(10));
        box.add(line);

        return box;
    }

    // ================= KOLOM INPUT (LABEL DI ATAS) =================

    private void addField(
            JPanel panel,
            String labelText,
            JComponent input,
            int col,
            int row,
            int span
    ) {

        int cols = 2;

        boolean lastCol = (col + span >= cols);

        int rightGap = lastCol ? 0 : 18;
        int topGap = (row == 0) ? 0 : 12;

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = col;
        gbc.gridwidth = span;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JLabel label = new JLabel(labelText);

        label.setFont(appFont(Font.BOLD, FONT_SMALL));
        label.setForeground(BROWN_DARK);

        gbc.gridy = row * 2;
        gbc.insets = new Insets(topGap, 0, 5, rightGap);

        panel.add(label, gbc);

        gbc.gridy = row * 2 + 1;
        gbc.insets = new Insets(0, 0, 0, rightGap);

        panel.add(input, gbc);
    }

    // label di atas, input di bawah (dipakai di kartu kiri) - rata tengah
    private JPanel stackedField(String labelText, JComponent input) {

        JLabel label = new JLabel(labelText);

        label.setFont(appFont(Font.BOLD, FONT_SMALL));
        label.setForeground(BROWN_DARK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JPanel box = new JPanel();

        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(label);
        box.add(Box.createVerticalStrut(5));
        box.add(input);

        return box;
    }

    // ================= KARTU KIRI (FOTO + INFO AKUN) =================

    private void createLeftCard() {

        RoundedPanel card = new RoundedPanel(
                new BorderLayout(0, 14)
        );

        card.setBorder(
                new EmptyBorder(16, 22, 18, 22)
        );

        card.setPreferredSize(new Dimension(310, 100));

        card.add(
                heading("Foto & Akun",
                        "Foto: JPG / PNG, maks. 5 MB."),
                BorderLayout.NORTH
        );

        photoPanel = new PhotoPanel();
        photoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnPilihFoto = createButton("PILIH FOTO", BTN_BLUE, 118);
        btnHapusFoto = createButton("HAPUS FOTO", BTN_RED, 118);

        JPanel photoButtons = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 8, 0)
        );

        photoButtons.setOpaque(false);
        photoButtons.setAlignmentX(Component.CENTER_ALIGNMENT);
        photoButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        photoButtons.add(btnPilihFoto);
        photoButtons.add(btnHapusFoto);

        JLabel photoNote = new JLabel(
                "Foto tersimpan setelah klik Simpan Perubahan."
        );

        photoNote.setFont(appFont(Font.PLAIN, 10));
        photoNote.setForeground(MUTED);
        photoNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        txtUsername = new InputField(null, true);
        txtRole = new InputField(null, true);
        txtStatus = new InputField(null, true);

        JPanel body = new JPanel();

        body.setOpaque(false);

        body.setLayout(
                new BoxLayout(body, BoxLayout.Y_AXIS)
        );

        body.add(photoPanel);
        body.add(Box.createVerticalStrut(10));
        body.add(photoButtons);
        body.add(Box.createVerticalStrut(6));
        body.add(photoNote);
        body.add(Box.createVerticalStrut(18));
        body.add(stackedField("Username", txtUsername));
        body.add(Box.createVerticalStrut(12));
        body.add(stackedField("Role", txtRole));
        body.add(Box.createVerticalStrut(12));
        body.add(stackedField("Status Akun", txtStatus));

        card.add(body, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 0, 16);

        mainContent.add(card, gbc);

        btnPilihFoto.addActionListener(e -> pilihFoto());
        btnHapusFoto.addActionListener(e -> hapusFoto());
    }

    // ================= KOLOM KANAN =================

    private void createRightColumn() {

        JPanel column = new JPanel(new BorderLayout(0, 16));

        column.setOpaque(false);

        column.add(createProfileCard(), BorderLayout.NORTH);
        column.add(createPasswordCard(), BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;

        mainContent.add(column, gbc);
    }

    // ----- Bagian A: Edit Profil -----

    private JPanel createProfileCard() {

        RoundedPanel card = new RoundedPanel(
                new BorderLayout(0, 12)
        );

        card.setBorder(
                new EmptyBorder(16, 22, 16, 22)
        );

        card.add(
                heading("Edit Profil",
                        "Ubah data diri, lalu klik Simpan Perubahan agar tersimpan ke database."),
                BorderLayout.NORTH
        );

        txtNama = new InputField("Masukkan nama lengkap", false);
        txtEmail = new InputField("contoh: operator@gmail.com", false);
        txtNoHp = new InputField("contoh: 08123456789", false);

        JPanel inputPanel = new JPanel(new GridBagLayout());

        inputPanel.setOpaque(false);

        addField(inputPanel, "Nama Lengkap", txtNama, 0, 0, 2);
        addField(inputPanel, "Email", txtEmail, 0, 1, 1);
        addField(inputPanel, "Nomor HP", txtNoHp, 1, 1, 1);

        btnSimpan = createButton("SIMPAN PERUBAHAN", BTN_BLUE, 180);
        btnResetProfil = createButton("RESET FORM", BTN_GRAY, 120);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 0)
        );

        buttonPanel.setOpaque(false);

        buttonPanel.add(btnSimpan);
        buttonPanel.add(btnResetProfil);

        JPanel formBody = new JPanel(
                new BorderLayout(0, 14)
        );

        formBody.setOpaque(false);

        formBody.add(inputPanel, BorderLayout.CENTER);
        formBody.add(buttonPanel, BorderLayout.SOUTH);

        card.add(formBody, BorderLayout.CENTER);

        btnSimpan.addActionListener(e -> simpanProfil());
        btnResetProfil.addActionListener(e -> loadProfile());

        return card;
    }

    // ----- Bagian B: Ganti Password -----

    private JPanel createPasswordCard() {

        RoundedPanel card = new RoundedPanel(
                new BorderLayout(0, 12)
        );

        card.setBorder(
                new EmptyBorder(16, 22, 16, 22)
        );

        card.add(
                heading("Ganti Password",
                        "Masukkan password lama, lalu password baru (minimal 6 karakter)."),
                BorderLayout.NORTH
        );

        pwdLama = new InputPassword("Masukkan password lama");
        pwdBaru = new InputPassword("Masukkan password baru");
        pwdKonfirmasi = new InputPassword("Ulangi password baru");

        JPanel inputPanel = new JPanel(new GridBagLayout());

        inputPanel.setOpaque(false);

        addField(inputPanel, "Password Lama", pwdLama, 0, 0, 2);
        addField(inputPanel, "Password Baru", pwdBaru, 0, 1, 1);
        addField(inputPanel, "Konfirmasi Password Baru", pwdKonfirmasi, 1, 1, 1);

        chkTampil = new JCheckBox("Tampilkan password");
        chkTampil.setFont(appFont(Font.PLAIN, FONT_SMALL));
        chkTampil.setForeground(TEXT);
        chkTampil.setOpaque(false);
        chkTampil.setFocusPainted(false);
        chkTampil.setCursor(new Cursor(Cursor.HAND_CURSOR));

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(10, 0, 0, 0);

        inputPanel.add(chkTampil, gbc);

        btnGantiPassword = createButton("GANTI PASSWORD", BTN_GREEN, 160);
        btnKosongkan = createButton("KOSONGKAN", BTN_GRAY, 120);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 0)
        );

        buttonPanel.setOpaque(false);

        buttonPanel.add(btnGantiPassword);
        buttonPanel.add(btnKosongkan);

        JPanel formBody = new JPanel(
                new BorderLayout(0, 14)
        );

        formBody.setOpaque(false);

        formBody.add(inputPanel, BorderLayout.CENTER);
        formBody.add(buttonPanel, BorderLayout.SOUTH);

        JPanel top = new JPanel(new BorderLayout());

        top.setOpaque(false);
        top.add(formBody, BorderLayout.NORTH);

        card.add(top, BorderLayout.CENTER);

        final char defaultEcho = pwdLama.getEchoChar();

        chkTampil.addActionListener(e -> {

            char echo = chkTampil.isSelected() ? (char) 0 : defaultEcho;

            pwdLama.setEchoChar(echo);
            pwdBaru.setEchoChar(echo);
            pwdKonfirmasi.setEchoChar(echo);
        });

        btnGantiPassword.addActionListener(e -> gantiPassword());
        btnKosongkan.addActionListener(e -> clearPasswordFields());

        return card;
    }

    // ================= MEMUAT PROFIL DARI SESSION =================

    private void loadProfile() {

        User sessionUser = UserSession.getCurrentUser();

        if (sessionUser == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Sesi login tidak ditemukan. Silakan login kembali.",
                    "Sesi Berakhir",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        try {

            current = dao.findProfile(sessionUser.getIdUser());

            if (current == null) {

                showError("Data akun tidak ditemukan di database.");

                return;
            }

            txtUsername.setText(current.getUsername());
            txtRole.setText(current.getRole());
            txtStatus.setText(current.isAktif() ? "Aktif" : "Nonaktif");

            txtNama.setText(nvl(current.getNamaLengkap()));
            txtEmail.setText(nvl(current.getEmail()));
            txtNoHp.setText(nvl(current.getNoHp()));

            pendingFoto = null;
            fotoChanged = false;

            photoPanel.setPhoto(
                    ImageUtil.fromBytes(current.getFoto()),
                    initialOf(current)
            );

        } catch (SQLException ex) {

            showError("Gagal memuat profil: " + ex.getMessage());
        }
    }

    // ================= PILIH / HAPUS FOTO =================

    private void pilihFoto() {

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle("Pilih Foto Profil");

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "Gambar (JPG, PNG, GIF)",
                        "jpg", "jpeg", "png", "gif"
                )
        );

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        if (file.length() > MAX_FOTO_BYTES) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ukuran foto maksimal 5 MB.",
                    "Validasi",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        try {

            byte[] data = ImageUtil.toAvatarJpeg(file, 256);

            pendingFoto = data;
            fotoChanged = true;

            photoPanel.setPhoto(
                    ImageUtil.fromBytes(data),
                    initialOf(current)
            );

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Validasi",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private void hapusFoto() {

        pendingFoto = null;
        fotoChanged = true;

        photoPanel.setPhoto(null, initialOf(current));
    }

    // ================= SIMPAN PERUBAHAN PROFIL =================

    private void simpanProfil() {

        User sessionUser = UserSession.getCurrentUser();

        if (sessionUser == null) {

            showError("Sesi login tidak ditemukan. Silakan login kembali.");

            return;
        }

        String nama = txtNama.getText().trim();
        String email = txtEmail.getText().trim();
        String noHp = txtNoHp.getText().trim();

        if (nama.isEmpty()) {

            warn("Nama lengkap wajib diisi.");
            txtNama.requestFocus();

            return;
        }

        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {

            warn("Format email tidak valid. Contoh: operator@gmail.com");
            txtEmail.requestFocus();

            return;
        }

        if (!noHp.isEmpty() && !HP_PATTERN.matcher(noHp).matches()) {

            warn("Nomor HP harus berupa angka 8-15 digit. Contoh: 08123456789");
            txtNoHp.requestFocus();

            return;
        }

        try {

            boolean ok = dao.updateProfile(
                    sessionUser.getIdUser(),
                    nama,
                    email,
                    noHp,
                    fotoChanged,
                    pendingFoto
            );

            if (!ok) {

                showError("Profil tidak berhasil disimpan.");

                return;
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Profil berhasil diperbarui.",
                    "Informasi",
                    JOptionPane.INFORMATION_MESSAGE
            );

            loadProfile();

        } catch (SQLException ex) {

            showError("Gagal menyimpan profil: " + ex.getMessage());
        }
    }

    // ================= GANTI PASSWORD =================

    private void gantiPassword() {

        User sessionUser = UserSession.getCurrentUser();

        if (sessionUser == null) {

            showError("Sesi login tidak ditemukan. Silakan login kembali.");

            return;
        }

        char[] lama = pwdLama.getPassword();
        char[] baru = pwdBaru.getPassword();
        char[] konfirmasi = pwdKonfirmasi.getPassword();

        try {

            dao.changePassword(
                    sessionUser.getIdUser(),
                    lama,
                    baru,
                    konfirmasi
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Password berhasil diubah.\n"
                    + "Gunakan password baru saat login berikutnya.",
                    "Informasi",
                    JOptionPane.INFORMATION_MESSAGE
            );

            clearPasswordFields();

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Validasi",
                    JOptionPane.WARNING_MESSAGE
            );

        } catch (SQLException ex) {

            showError("Gagal mengganti password: " + ex.getMessage());

        } finally {

            Arrays.fill(lama, '\0');
            Arrays.fill(baru, '\0');
            Arrays.fill(konfirmasi, '\0');
        }
    }

    private void clearPasswordFields() {

        pwdLama.setText("");
        pwdBaru.setText("");
        pwdKonfirmasi.setText("");

        pwdLama.requestFocus();
    }

    // ================= BANTUAN =================

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private String initialOf(UserProfile p) {

        if (p == null) return "?";

        String source = (p.getNamaLengkap() != null
                && !p.getNamaLengkap().trim().isEmpty())
                ? p.getNamaLengkap().trim()
                : p.getUsername();

        if (source == null || source.isEmpty()) return "?";

        return source.substring(0, 1).toUpperCase();
    }

    private void warn(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Validasi",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Terjadi Kesalahan",
                JOptionPane.ERROR_MESSAGE
        );
    }
}