import arayuz.AnaPencere;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AnaPencere pencere = new AnaPencere();
            pencere.setVisible(true);
        });
    }
}
