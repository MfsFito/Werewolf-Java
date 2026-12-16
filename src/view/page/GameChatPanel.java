// TIO

package view.page;

import controller.ClientController;
import view.UiTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import model.enums.ChatChannel;

class GameChatPanel extends JPanel {

    private final ClientController controller;
    private final JTabbedPane chatTabs = new JTabbedPane();
    private final JTextArea[] chatAreas = new JTextArea[4];
    private final JTextField chatInput = new JTextField();
    private final JButton sendChatButton = new JButton("Kirim");

    private ChatChannel selectedChannel = ChatChannel.PUBLIC;
    private Runnable onReadOnlyAttempt;

    GameChatPanel(ClientController controller, Runnable onReadOnlyAttempt) {
        this.controller = controller;
        this.onReadOnlyAttempt = onReadOnlyAttempt;

        setLayout(new BorderLayout(8, 8));
        setBackground(UiTheme.NIGHT_PANEL);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(UiTheme.heading("Chat Desa"), BorderLayout.NORTH);

        addChatTab(0, "Diskusi");
        addChatTab(1, "Serigala");
        addChatTab(2, "Arwah");
        addChatTab(3, "Sistem");

        UiTheme.styleButton(sendChatButton, UiTheme.BLUE, Color.WHITE);

        JPanel input = new JPanel(new BorderLayout(5, 5));
        input.setOpaque(false);
        input.add(chatInput, BorderLayout.CENTER);
        input.add(sendChatButton, BorderLayout.EAST);

        add(chatTabs, BorderLayout.CENTER);
        add(input, BorderLayout.SOUTH);

        chatTabs.addChangeListener(e -> {
            selectedChannel = channelForIndex(chatTabs.getSelectedIndex());
            updatePermissions();
        });

        sendChatButton.addActionListener(e -> sendChat());
        chatInput.addActionListener(e -> sendChat());
    }

    private void addChatTab(int index, String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(UiTheme.NIGHT_CARD);
        area.setForeground(UiTheme.TEXT);
        area.setFont(new Font("SansSerif", Font.PLAIN, 12));
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        chatAreas[index] = area;
        chatTabs.addTab(title, new JScrollPane(area));
    }

    void updatePermissions() {
        boolean canWrite = controller.canWriteChat(selectedChannel);
        chatInput.setEnabled(canWrite);
        sendChatButton.setEnabled(canWrite);
        chatInput.setToolTipText(canWrite ? "Tulis pesan..." : "Kanal ini sedang read-only atau tidak tersedia.");

        chatTabs.setEnabledAt(1, controller.canAccessWerewolfChat());
        chatTabs.setEnabledAt(2, controller.canAccessGhostChat());
    }

    void appendMessage(ChatChannel channel, String sender, String content) {
        int index = indexForChannel(channel);
        if (index < 0 || chatAreas[index] == null) {
            return;
        }
        chatAreas[index].append(sender + ": " + content + "\n");
        chatAreas[index].setCaretPosition(chatAreas[index].getDocument().getLength());
    }

    void selectGhostTab() {
        chatTabs.setSelectedIndex(2);
    }

    void clearAll() {
        for (JTextArea area : chatAreas) {
            if (area != null) {
                area.setText("");
            }
        }
        chatTabs.setSelectedIndex(0);
    }

    String getSystemLogText() {
        return chatAreas[3] == null ? "" : chatAreas[3].getText();
    }

    private void sendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        if (selectedChannel == ChatChannel.SYSTEM_LOG) {
            if (onReadOnlyAttempt != null) {
                onReadOnlyAttempt.run();
            }
            return;
        }
        controller.sendChat(selectedChannel, text);
        chatInput.setText("");
    }

    private static ChatChannel channelForIndex(int index) {
        switch (index) {
            case 0: return ChatChannel.PUBLIC;
            case 1: return ChatChannel.WEREWOLF;
            case 2: return ChatChannel.GHOST;
            default: return ChatChannel.SYSTEM_LOG;
        }
    }

    private static int indexForChannel(ChatChannel channel) {
        if (channel == null) {
            return -1;
        }
        switch (channel) {
            case PUBLIC: return 0;
            case WEREWOLF: return 1;
            case GHOST: return 2;
            case SYSTEM_LOG: return 3;
            default: return -1;
        }
    }
}
