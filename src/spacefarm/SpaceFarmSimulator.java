package spacefarm;

import javax.swing.*;

public class SpaceFarmSimulator {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new MissionDesignScreen().setVisible(true);
        });
    }
}
