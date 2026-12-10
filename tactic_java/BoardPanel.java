import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Map;

/** Panneau Swing qui dessine le plateau et transmet les clics au modèle. */
public class BoardPanel extends JPanel {
    public static final int TILE_SIZE = 60;
    private final GameModel model;

    /** Crée le panneau ; onActionDone est appelé après chaque clic (rafraîchissement de l'interface). */
    public BoardPanel(GameModel model, Runnable onActionDone) {
        this.model = model;
        setPreferredSize(new Dimension(GameModel.GRID_SIZE * TILE_SIZE, GameModel.GRID_SIZE * TILE_SIZE));

        addMouseListener(new MouseAdapter() {
            /** Convertit le clic en coordonnées de case et le transmet au modèle. */
            @Override
            public void mousePressed(MouseEvent e) {
                model.handleTileClick(e.getX() / TILE_SIZE, e.getY() / TILE_SIZE);
                repaint(); // avant le callback : un éventuel dialogue modal voit déjà le bon plateau
                if (onActionDone != null) onActionDone.run();
            }
        });
    }

    /** Dessine, dans l'ordre : terrain, cases de déplacement, unités, sélection, cibles. */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawTerrain(g2);

        g2.setColor(new Color(0, 120, 255, 85));
        for (Position p : model.getValidMoves()) {
            g2.fillRect(p.x() * TILE_SIZE, p.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }

        for (Map.Entry<Position, Unit> e : model.getUnits().entrySet()) {
            drawUnit(g2, e.getValue(), e.getKey().x() * TILE_SIZE, e.getKey().y() * TILE_SIZE);
        }

        Position sel = model.getSelectedPos();
        if (sel != null) {
            g2.setColor(Color.YELLOW);
            g2.setStroke(new BasicStroke(3f));
            g2.drawRect(sel.x() * TILE_SIZE + 1, sel.y() * TILE_SIZE + 1, TILE_SIZE - 2, TILE_SIZE - 2);
        }

        for (Position p : model.getValidTargets()) {
            g2.setColor(new Color(255, 0, 0, 95));
            g2.fillRect(p.x() * TILE_SIZE, p.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            g2.setColor(Color.RED);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRect(p.x() * TILE_SIZE + 2, p.y() * TILE_SIZE + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    /** Dessine toutes les cases de terrain (plaine, forêt, montagne, eau, QG) avec leur quadrillage. */
    private void drawTerrain(Graphics2D g2) {
        for (int x = 0; x < GameModel.GRID_SIZE; x++) {
            for (int y = 0; y < GameModel.GRID_SIZE; y++) {
                Position pos = new Position(x, y);
                int px = x * TILE_SIZE;
                int py = y * TILE_SIZE;

                switch (model.terrainAt(pos)) {
                    case FORET -> fill(g2, px, py, new Color(46, 139, 87));
                    case MONTAGNE -> {
                        fill(g2, px, py, new Color(120, 110, 100));
                        g2.setColor(new Color(80, 72, 65));
                        g2.fillPolygon(new int[]{px + 8, px + TILE_SIZE / 2, px + TILE_SIZE - 8},
                                       new int[]{py + TILE_SIZE - 8, py + 10, py + TILE_SIZE - 8}, 3);
                    }
                    case EAU -> {
                        fill(g2, px, py, new Color(40, 110, 180));
                        g2.setColor(new Color(135, 206, 250));
                        g2.drawArc(px + 10, py + 24, 18, 10, 0, 180);
                        g2.drawArc(px + 28, py + 32, 18, 10, 0, 180);
                    }
                    case QG -> fill(g2, px, py, model.hqOwnerAt(pos) == 1
                            ? new Color(255, 215, 0) : new Color(100, 149, 237));
                    default -> fill(g2, px, py, new Color(154, 205, 50));
                }
                g2.setColor(Color.DARK_GRAY);
                g2.drawRect(px, py, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    /** Remplit une case entière avec la couleur donnée. */
    private void fill(Graphics2D g2, int px, int py, Color c) {
        g2.setColor(c);
        g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);
    }

    /** Dessine une unité (forme selon son type, couleur selon son joueur) et sa barre de PV. */
    private void drawUnit(Graphics2D g2, Unit u, int px, int py) {
        Color fill = (u.getOwner() == 1) ? new Color(210, 45, 45) : new Color(35, 85, 210);
        if (u.hasActed()) fill = fill.darker();
        g2.setColor(fill);

        int cx = px + TILE_SIZE / 2;
        int cy = py + TILE_SIZE / 2;

        switch (u.getType()) {
            case CAVALIER -> {
                int[] dx = {cx, px + TILE_SIZE - 6, cx, px + 6};
                int[] dy = {py + 8, cy, py + TILE_SIZE - 12, cy};
                g2.fillPolygon(dx, dy, 4);
                g2.setColor(Color.WHITE);
                g2.drawPolygon(dx, dy, 4);
            }
            case ARCHER -> {
                int[] tx = {cx, px + 8, px + TILE_SIZE - 8};
                int[] ty = {py + 8, py + TILE_SIZE - 12, py + TILE_SIZE - 12};
                g2.fillPolygon(tx, ty, 3);
                g2.setColor(Color.WHITE);
                g2.drawPolygon(tx, ty, 3);
            }
            case PIQUIER -> {
                g2.fillRoundRect(px + 9, py + 8, TILE_SIZE - 18, TILE_SIZE - 20, 8, 8);
                g2.setColor(Color.WHITE);
                g2.drawRoundRect(px + 9, py + 8, TILE_SIZE - 18, TILE_SIZE - 20, 8, 8);
            }
        }

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        String label = String.valueOf(u.getSymbol());
        g2.drawString(label, cx - g2.getFontMetrics().stringWidth(label) / 2, cy + 4);

        // Barre de PV
        int barW = TILE_SIZE - 12;
        int hpW = barW * u.getHp() / Unit.MAX_HP;
        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(px + 6, py + TILE_SIZE - 9, barW, 5);
        g2.setColor(u.getHp() > 5 ? new Color(60, 200, 60) : u.getHp() > 2 ? Color.ORANGE : Color.RED);
        g2.fillRect(px + 6, py + TILE_SIZE - 9, hpW, 5);
    }
}
