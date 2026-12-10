import java.awt.*;
import java.util.List;
import javax.swing.*;

/** Fenêtre principale du jeu en mode graphique (Swing), pour deux joueurs en local. */
public class Tactic extends JFrame {
    private final GameModel model = new GameModel();
    private final BoardPanel board;
    private final JLabel status = new JLabel();
    private final JButton btnEndTurn = new JButton();
    private final JButton btnResign = new JButton();
    private final JButton btnReplay = new JButton("Rejouer");
    private boolean victoryShown = false;

    /** Construit la fenêtre : plateau, barre de statut et boutons (fin de tour, abandon, rejouer). */
    public Tactic() {
        setTitle("Tactic");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        board = new BoardPanel(model, this::refresh);

        btnEndTurn.addActionListener(e -> {
            model.switchTurn();
            board.repaint();
            refresh();
        });

        btnResign.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Joueur " + model.getCurrentPlayer() + ", voulez-vous vraiment abandonner ?",
                    "Abandonner", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                model.resign();
                board.repaint();
                refresh();
            }
        });

        btnReplay.addActionListener(e -> newGame());

        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        status.setPreferredSize(new Dimension(GameModel.GRID_SIZE * BoardPanel.TILE_SIZE, 44));
        status.setText("Tour du Joueur 1.");

        JPanel buttons = new JPanel(new GridLayout(1, 3));
        buttons.add(btnEndTurn);
        buttons.add(btnResign);
        buttons.add(btnReplay);

        setLayout(new BorderLayout());
        add(status, BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        refresh();
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    /** Démarre une nouvelle partie : réinitialise le modèle et l'affichage. */
    private void newGame() {
        model.reset();
        victoryShown = false;
        status.setText("Tour du Joueur 1.");
        board.repaint();
        refresh();
    }

    /** Met à jour la barre de statut et les boutons ; affiche le dialogue de fin de partie (une seule fois). */
    private void refresh() {
        List<String> events = model.pollEvents();
        if (!events.isEmpty()) {
            status.setText("<html>" + String.join(" | ", events) + "</html>");
        }
        boolean over = model.isGameOver();
        btnEndTurn.setText("Fin du tour (Joueur " + model.getCurrentPlayer() + ")");
        btnResign.setText("Abandonner (Joueur " + model.getCurrentPlayer() + ")");
        btnEndTurn.setEnabled(!over);
        btnResign.setEnabled(!over);

        if (over && !victoryShown) { // un seul dialogue, même si on continue de cliquer
            victoryShown = true;
            SwingUtilities.invokeLater(() -> {
                Object[] options = {"Rejouer", "Fermer"};
                int choice = JOptionPane.showOptionDialog(this,
                        "Victoire du Joueur " + model.getWinner() + " !",
                        "Fin de partie", JOptionPane.DEFAULT_OPTION,
                        JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
                if (choice == 0) newGame();
            });
        }
    }

    /** Point d'entrée : lance la fenêtre dans le thread d'événements Swing. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Tactic().setVisible(true));
    }
}
