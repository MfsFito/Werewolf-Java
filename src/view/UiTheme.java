package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

public final class UiTheme {

    public static final Color NIGHT_BG = new Color(13, 23, 52);
    public static final Color NIGHT_PANEL = new Color(23, 37, 65);
    public static final Color NIGHT_CARD = new Color(31, 48, 80);
    public static final Color DAY_BG = new Color(45, 34, 28);
    public static final Color DAY_PANEL = new Color(59, 44, 35);
    public static final Color DAY_CARD = new Color(76, 57, 44);
    public static final Color BORDER = new Color(58, 77, 109);
    public static final Color TEXT = new Color(242, 245, 252);
    public static final Color MUTED = new Color(173, 188, 211);
    public static final Color GOLD = new Color(230, 177, 83);
    public static final Color GREEN = new Color(84, 190, 137);
    public static final Color RED = new Color(210, 91, 99);
    public static final Color BLUE = new Color(76, 123, 201);

    public static final Color AUTH_BACKGROUND = new Color(9, 14, 29);
    public static final Color AUTH_SURFACE = new Color(17, 26, 51);
    public static final Color AUTH_CARD = new Color(23, 34, 62);
    public static final Color AUTH_INPUT = new Color(11, 17, 32);
    public static final Color AUTH_BORDER = new Color(48, 65, 101);
    public static final Color AUTH_TEXT = new Color(240, 244, 255);
    public static final Color AUTH_MUTED = new Color(158, 173, 202);
    public static final Color AUTH_ACCENT = new Color(79, 70, 229);
    public static final Color AUTH_ACCENT_HOVER = new Color(101, 83, 242);
    public static final Color AUTH_PURPLE = new Color(124, 58, 237);
    public static final Color AUTH_ERROR = new Color(248, 113, 113);
    public static final Color AUTH_SUCCESS = new Color(34, 197, 94);

    private static final int AVATAR_SIZE = 36;
    private static final ImageIcon[] VILLAGER_CACHE = new ImageIcon[12];
    private static Image backgroundImage;
    private static ImageIcon werewolfIcon;
    private static ImageIcon seerIcon;
    private static ImageIcon guardianIcon;
    private static ImageIcon hunterIcon;
    private static ImageIcon framerIcon;

    private UiTheme() {
    }

    public static JPanel cardPanel(Color color) {
        JPanel panel = new JPanel();
        panel.setBackground(color);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER, 1, true),
            new EmptyBorder(8, 8, 8, 8)
        ));
        return panel;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Georgia", Font.BOLD, 18));
        return label;
    }

    public static JLabel bodyLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return label;
    }

    public static void styleButton(JButton button, Color bg, Color fg) {
        button.setBackground(bg);
        button.setForeground(fg);
        button.setOpaque(true);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 13, 9, 13));
    }

    public static void styleToggle(JToggleButton button) {
        button.setBackground(NIGHT_CARD);
        button.setForeground(TEXT);
        button.setOpaque(true);
        button.setFocusPainted(false);
    }

    public static JPanel createAuthBackdrop() {
        return createMainMenuBackdrop();
    }

    public static JPanel createMainMenuBackdrop() {
        return new JPanel(new java.awt.BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                Image image = getBackgroundImage();
                if (image != null) {
                    double scale = Math.max(
                            (double) getWidth() / image.getWidth(this),
                            (double) getHeight() / image.getHeight(this));
                    int imageWidth = (int) Math.ceil(image.getWidth(this) * scale);
                    int imageHeight = (int) Math.ceil(image.getHeight(this) * scale);
                    int x = (getWidth() - imageWidth) / 2;
                    int y = (getHeight() - imageHeight) / 2;
                    g.drawImage(image, x, y, imageWidth, imageHeight, this);
                    g.setColor(new Color(5, 10, 23, 86));
                } else {
                    g.setColor(AUTH_BACKGROUND);
                }
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
    }

    public static JPanel authCard() {
        JPanel panel = new JPanel();
        panel.setBackground(AUTH_SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(AUTH_BORDER, 1, true),
                new EmptyBorder(24, 28, 24, 28)));
        return panel;
    }

    public static void styleAuthInput(JTextField field) {
        field.setBackground(AUTH_INPUT);
        field.setForeground(AUTH_TEXT);
        field.setCaretColor(AUTH_TEXT);
        field.setSelectionColor(AUTH_ACCENT);
        field.setSelectedTextColor(Color.WHITE);
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(AUTH_BORDER, 1, true),
                new EmptyBorder(9, 12, 9, 12)));
    }

    public static void styleAuthInput(JPasswordField field) {
        styleAuthInput((JTextField) field);
    }

    public static void styleAuthButton(JButton button, boolean primary) {
        button.setBackground(primary ? AUTH_ACCENT : AUTH_CARD);
        button.setForeground(AUTH_TEXT);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(primary ? AUTH_ACCENT_HOVER : AUTH_BORDER, 1, true),
                new EmptyBorder(10, 14, 10, 14)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    public static JLabel authHeading(String text, int size) {
        JLabel label = new JLabel(text);
        label.setForeground(AUTH_TEXT);
        label.setFont(new Font("Georgia", Font.BOLD, size));
        return label;
    }

    public static JLabel authBody(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AUTH_MUTED);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return label;
    }

    public static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;");
    }

    /** Avatar default berbasis ID pemain, dipertahankan untuk kompatibilitas. */
    public static ImageIcon loadVillagerAvatar(int playerId) {
        int index = Math.floorMod(playerId - 1, 12) + 1;
        return loadVillagerAvatarByIndex(index);
    }

    /** Memuat avatar pilihan pemain (1 sampai 12) dari resources/avatars/villagers. */
    public static ImageIcon loadVillagerAvatarByIndex(int avatarIndex) {
        return loadVillagerAvatarByIndex(avatarIndex, AVATAR_SIZE);
    }

    /** Versi dengan ukuran khusus, misalnya untuk dialog profil. */
    public static ImageIcon loadVillagerAvatarByIndex(int avatarIndex, int size) {
        int safeIndex = avatarIndex < 1 || avatarIndex > 12 ? 1 : avatarIndex;
        String relative = String.format("avatars/villagers/villager_%02d.png", safeIndex);

        if (size == AVATAR_SIZE) {
            int cacheIndex = safeIndex - 1;
            if (VILLAGER_CACHE[cacheIndex] == null) {
                VILLAGER_CACHE[cacheIndex] = loadScaledIcon(relative, AVATAR_SIZE);
            }
            return VILLAGER_CACHE[cacheIndex];
        }

        return loadScaledIcon(relative, Math.max(16, size));
    }

    public static ImageIcon loadPlayerAvatar(PlayerViewData player, boolean revealRole) {
        if (player == null) {
            return null;
        }
        String role = player.getRole();
        if (!revealRole || role == null || "UNKNOWN".equals(role) || "UNASSIGNED".equals(role) || "VILLAGER".equals(role)) {
            return loadVillagerAvatarByIndex(player.getAvatarIndex());
        }

        if ("WEREWOLF".equals(role)) {
            if (werewolfIcon == null) {
                werewolfIcon = loadScaledIcon("avatars/roles/werewolf.png", AVATAR_SIZE);
            }
            return werewolfIcon;
        }
        if ("SEER".equals(role)) {
            if (seerIcon == null) {
                seerIcon = loadScaledIcon("avatars/roles/seer.png", AVATAR_SIZE);
            }
            return seerIcon;
        }
        if ("GUARDIAN".equals(role)) {
            if (guardianIcon == null) {
                guardianIcon = loadScaledIcon("avatars/roles/guardian.png", AVATAR_SIZE);
            }
            return guardianIcon;
        }
        if ("HUNTER".equals(role)) {
            if (hunterIcon == null) {
                hunterIcon = loadScaledIcon("avatars/roles/hunter.png", AVATAR_SIZE);
            }
            return hunterIcon;
        }
        if ("FRAMER".equals(role)) {
            if (framerIcon == null) {
                framerIcon = loadScaledIcon("avatars/roles/framer.png", AVATAR_SIZE);
            }
            return framerIcon;
        }
        return loadVillagerAvatarByIndex(player.getAvatarIndex());
    }

    private static ImageIcon loadScaledIcon(String relativeResourcePath, int size) {
        ImageIcon original = loadProjectImageIcon(relativeResourcePath);
        if (original == null || original.getIconWidth() <= 0) {
            return null;
        }
        Image scaled = original.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    private static Image getBackgroundImage() {
        if (backgroundImage != null) {
            return backgroundImage;
        }
        ImageIcon icon = loadProjectImageIcon("backgrounds/04-main-menu-background.png");
        if (icon != null) {
            backgroundImage = icon.getImage();
        }
        return backgroundImage;
    }

    public static ImageIcon loadProjectImageIcon(String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Path resource gambar tidak boleh kosong.");
        }

        URL resource = UiTheme.class.getResource("/" + relativePath.replace('\\', '/'));
        if (resource != null) {
            return new ImageIcon(resource);
        }

        File file = findProjectResource(relativePath);
        if (file != null) {
            return new ImageIcon(file.getAbsolutePath());
        }

        System.err.println("Resource gambar tidak ditemukan: " + relativePath);
        return null;
    }

    private static File findProjectResource(String relativePath) {
        File workingDirectory = new File(System.getProperty("user.dir"));
        File found = findResourceFrom(workingDirectory, relativePath);
        if (found != null) {
            return found;
        }

        URL codeLocation = UiTheme.class.getProtectionDomain().getCodeSource() == null
                ? null
                : UiTheme.class.getProtectionDomain().getCodeSource().getLocation();
        if (codeLocation == null || !"file".equalsIgnoreCase(codeLocation.getProtocol())) {
            return null;
        }

        try {
            File location = new File(codeLocation.toURI());
            File classDirectory = location.isFile() ? location.getParentFile() : location;
            return findResourceFrom(classDirectory, relativePath);
        } catch (URISyntaxException e) {
            System.err.println("Lokasi class aplikasi tidak valid saat mencari resource: " + e.getMessage());
            return null;
        }
    }

    private static File findResourceFrom(File directory, String relativePath) {
        for (int level = 0; directory != null && level < 6; level++, directory = directory.getParentFile()) {
            File candidate = new File(new File(directory, "resources"), relativePath);
            if (candidate.isFile()) {
                return candidate;
            }
        }
        return null;
    }
}
