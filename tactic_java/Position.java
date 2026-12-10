import java.util.List;

/** Coordonnées immuables d'une case de la grille (x = colonne, y = ligne). */
public record Position(int x, int y) {

    /** Distance de Manhattan (|dx| + |dy|) entre cette case et une autre. */
    public int manhattanDistance(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** Les 4 cases voisines (droite, gauche, bas, haut), sans vérification des limites de la grille. */
    public List<Position> neighbors() {
        return List.of(new Position(x + 1, y), new Position(x - 1, y),
                       new Position(x, y + 1), new Position(x, y - 1));
    }
}
