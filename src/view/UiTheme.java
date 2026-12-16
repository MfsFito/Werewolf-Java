// TIO

package view;

import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.io.File;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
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

    private static final int AVATAR_SIZE = 36;
    private static final ImageIcon[] VILLAGER_CACHE = new ImageIcon[12];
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

    public static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;");
    }

    public static ImageIcon loadVillagerAvatar(int playerId) {
        int index = Math.abs(playerId - 1) % 12;
        if (VILLAGER_CACHE[index] == null) {
            String relative = String.format("avatars/villagers/villager_%02d.png", index + 1);
            VILLAGER_CACHE[index] = loadScaledIcon(relative, AVATAR_SIZE);
        }
        return VILLAGER_CACHE[index];
    }

    public static ImageIcon loadPlayerAvatar(PlayerViewData player, boolean revealRole) {
        if (player == null) {
            return null;
        }
        String role = player.getRole();
        if (!revealRole || role == null || "UNKNOWN".equals(role) || "UNASSIGNED".equals(role) || "VILLAGER".equals(role)) {
            return loadVillagerAvatar(player.getId());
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
        return loadVillagerAvatar(player.getId());
    }

    private static ImageIcon loadScaledIcon(String relativeResourcePath, int size) {
        ImageIcon original = null;
        URL resource = UiTheme.class.getResource("/" + relativeResourcePath);
        if (resource != null) {
            original = new ImageIcon(resource);
        } else {
            File file = new File("resources/" + relativeResourcePath);
            if (file.exists()) {
                original = new ImageIcon(file.getPath());
            }
        }
        if (original == null || original.getIconWidth() <= 0) {
            return null;
        }
        Image scaled = original.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }
}
