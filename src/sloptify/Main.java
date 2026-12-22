package sloptify;

import sloptify.ui.MainFrame;
import sloptify.ui.Theme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// Entry point for Sloptify music player
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Apply Comic Sans across default dialogs
        UIManager.put("Label.font", Theme.FONT_BODY);
        UIManager.put("Button.font", Theme.FONT_BODY);
        UIManager.put("TextField.font", Theme.FONT_BODY);
        UIManager.put("Menu.font", Theme.FONT_BODY);
        UIManager.put("MenuItem.font", Theme.FONT_BODY);
        UIManager.put("OptionPane.messageFont", Theme.FONT_BODY);
        UIManager.put("OptionPane.buttonFont", Theme.FONT_BODY);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
