import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Règles du jeu + état de la partie (aucune dépendance à Swing ni à la console).
 *
 * Règles : une unité peut se déplacer puis attaquer, ou attaquer
 * directement. Cliquer sur l'unité sélectionnée = "attendre" (termine son action).
 * Le défenseur survivant contre-attaque s'il a l'attaquant à portée.
 * Victoire : élimination, ou garder une unité sur le QG adverse jusqu'au début de
 * son prochain tour. Un joueur peut aussi abandonner.
 */
public class GameModel {
    public static final int GRID_SIZE = 10;

    public enum Terrain {
        PLAINE(1), FORET(2), MONTAGNE(0), EAU(0), QG(1);

        private final int moveCost;

        /** Associe un coût de déplacement au terrain (0 = infranchissable). */
        Terrain(int moveCost) { this.moveCost = moveCost; }

        /** Coût en points de mouvement pour entrer sur ce terrain. */
        public int getMoveCost() { return moveCost; }

        /** true si une unité peut entrer sur ce terrain. */
        public boolean isPassable() { return moveCost > 0; }
    }

    public enum ActionResult { INVALID, SELECTED, DESELECTED, MOVED, WAITED, ATTACKED, KILLED }

    // Lignes = y, colonnes = x. . plaine, F forêt, M montagne, W eau, 1/2 QG des joueurs
    private static final String[] LAYOUT = {
            "1.........",
            "..........",
            "..F.......",
            "..F.M.W...",
            "....M.....",
            ".....M....",
            "...WWM.F..",
            ".......F..",
            "..........",
            ".........2"
    };

    private final Terrain[][] grid = new Terrain[GRID_SIZE][GRID_SIZE];
    private final Position[] hq = new Position[3]; // index = joueur
    private final Map<Position, Unit> units = new HashMap<>();
    private final List<String> events = new ArrayList<>();
    private int nextId = 1;

    private int currentPlayer = 1;
    private int winner = 0; // 0 = en cours
    private Position selectedPos = null;
    private List<Position> validMoves = List.of();
    private List<Position> validTargets = List.of();

    /** Crée une nouvelle partie prête à jouer. */
    public GameModel() {
        reset();
    }

    /** Remet la partie à zéro (carte, unités, tour, victoire). */
    public void reset() {
        units.clear();
        events.clear();
        nextId = 1;
        currentPlayer = 1;
        winner = 0;
        clearSelection();
        initMap();
        initUnits();
    }

    /** Le joueur courant abandonne : l'adversaire gagne. */
    public void resign() {
        if (isGameOver()) return;
        winner = (currentPlayer == 1) ? 2 : 1;
        clearSelection();
        log("Le Joueur " + currentPlayer + " abandonne.");
    }

    /** Construit la grille de terrain et repère les QG à partir de LAYOUT. */
    private void initMap() {
        for (int y = 0; y < GRID_SIZE; y++) {
            for (int x = 0; x < GRID_SIZE; x++) {
                char c = LAYOUT[y].charAt(x);
                grid[x][y] = switch (c) {
                    case 'F' -> Terrain.FORET;
                    case 'M' -> Terrain.MONTAGNE;
                    case 'W' -> Terrain.EAU;
                    case '1', '2' -> {
                        hq[c - '0'] = new Position(x, y);
                        yield Terrain.QG;
                    }
                    default -> Terrain.PLAINE;
                };
            }
        }
    }

    /** Place les unités de départ des deux joueurs près de leur QG. */
    private void initUnits() {
        addUnit(new Position(1, 0), UnitType.CAVALIER, 1);
        addUnit(new Position(0, 1), UnitType.ARCHER, 1);
        addUnit(new Position(1, 1), UnitType.PIQUIER, 1);
        addUnit(new Position(GRID_SIZE - 2, GRID_SIZE - 1), UnitType.CAVALIER, 2);
        addUnit(new Position(GRID_SIZE - 1, GRID_SIZE - 2), UnitType.ARCHER, 2);
        addUnit(new Position(GRID_SIZE - 2, GRID_SIZE - 2), UnitType.PIQUIER, 2);
    }

    // ---- Accès (package-private : utilisés par les tests) ----

    /** Ajoute une unité sur la case donnée et la renvoie (utilisé à l'init et par les tests). */
    Unit addUnit(Position pos, UnitType type, int owner) {
        Unit u = new Unit(nextId++, type, owner);
        units.put(pos, u);
        return u;
    }

    /** Supprime toutes les unités et la sélection (utilisé par les tests). */
    void clearUnits() {
        units.clear();
        clearSelection();
    }

    // ---- Requêtes ----

    /** true si la case est dans la grille et que son terrain est franchissable. */
    public boolean isPassable(Position pos) {
        return inBounds(pos) && grid[pos.x()][pos.y()].isPassable();
    }

    /** true si la position est dans les limites de la grille. */
    private boolean inBounds(Position p) {
        return p.x() >= 0 && p.x() < GRID_SIZE && p.y() >= 0 && p.y() < GRID_SIZE;
    }

    /** Terrain de la case donnée. */
    public Terrain terrainAt(Position pos) { return grid[pos.x()][pos.y()]; }

    /** 1 ou 2 si la case est le QG de ce joueur, 0 sinon. */
    public int hqOwnerAt(Position pos) {
        if (pos.equals(hq[1])) return 1;
        if (pos.equals(hq[2])) return 2;
        return 0;
    }

    /** Unité présente sur la case, ou null. */
    public Unit getUnitAt(Position pos) { return units.get(pos); }

    /** Déplacement avec coût de terrain : les ennemis bloquent, les alliés se traversent. */
    public List<Position> computeValidMoves(Position from, Unit u) {
        Map<Position, Integer> cost = new HashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        cost.put(from, 0);
        queue.add(from);
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            for (Position n : p.neighbors()) {
                if (!isPassable(n)) continue;
                Unit other = units.get(n);
                if (other != null && other.getOwner() != u.getOwner()) continue;
                int c = cost.get(p) + terrainAt(n).getMoveCost();
                if (c > u.getMaxMove()) continue;
                Integer old = cost.get(n);
                if (old == null || c < old) {
                    cost.put(n, c);
                    queue.add(n);
                }
            }
        }
        return cost.keySet().stream()
                .filter(p -> !p.equals(from) && !units.containsKey(p))
                .sorted(Comparator.comparingInt(Position::y).thenComparingInt(Position::x))
                .collect(Collectors.toList());
    }

    /** Positions des unités ennemies à portée d'attaque de l'unité depuis la case donnée. */
    public List<Position> computeValidTargets(Position from, Unit u) {
        List<Position> targets = new ArrayList<>();
        for (Map.Entry<Position, Unit> e : units.entrySet()) {
            if (e.getValue().getOwner() != u.getOwner() && u.isInAttackRange(from, e.getKey())) {
                targets.add(e.getKey());
            }
        }
        return targets;
    }

    /** true si le joueur a encore au moins une unité qui n'a pas terminé son action. */
    public boolean hasRemainingActions(int player) {
        return units.values().stream().anyMatch(u -> u.getOwner() == player && !u.hasActed());
    }

    // ---- Actions ----

    /** Point d'entrée d'un clic sur une case : sélection, déplacement, attaque ou attente selon le contexte. */
    public ActionResult handleTileClick(int x, int y) {
        if (isGameOver()) return ActionResult.INVALID;
        Position pos = new Position(x, y);
        if (!inBounds(pos)) return ActionResult.INVALID;

        Unit clicked = units.get(pos);

        if (clicked != null && clicked.getOwner() == currentPlayer && !clicked.hasActed()) {
            if (pos.equals(selectedPos)) return waitSelected();
            return select(pos, clicked);
        }

        Unit selected = getSelectedUnit();
        if (selected == null) return ActionResult.INVALID;

        if (clicked != null && clicked.getOwner() != currentPlayer && validTargets.contains(pos)) {
            return attack(pos, clicked);
        }
        if (clicked == null && validMoves.contains(pos)) {
            return move(pos, selected);
        }
        clearSelection();
        return ActionResult.DESELECTED;
    }

    /** Sélectionne une unité et calcule ses déplacements et cibles possibles. */
    private ActionResult select(Position pos, Unit u) {
        selectedPos = pos;
        validMoves = u.hasMoved() ? List.of() : computeValidMoves(pos, u);
        validTargets = (!u.hasMoved() || u.getType().canAttackAfterMove())
                ? computeValidTargets(pos, u) : List.of();
        return ActionResult.SELECTED;
    }

    /** L'unité sélectionnée « attend » : son action est terminée sans attaquer. */
    private ActionResult waitSelected() {
        Unit u = getSelectedUnit();
        u.markActed();
        log(describe(u) + " attend.");
        clearSelection();
        afterAction();
        return ActionResult.WAITED;
    }

    /** Déplace l'unité sélectionnée ; termine son action si elle ne peut plus attaquer. */
    private ActionResult move(Position dest, Unit u) {
        units.remove(selectedPos);
        units.put(dest, u);
        u.markMoved();
        log(describe(u) + " se déplace en (" + dest.x() + "," + dest.y() + ").");

        selectedPos = dest;
        validMoves = List.of();
        validTargets = u.getType().canAttackAfterMove() ? computeValidTargets(dest, u) : List.of();
        if (validTargets.isEmpty()) {
            u.markActed();
            clearSelection();
        }
        afterAction();
        return ActionResult.MOVED;
    }

    /** Résout une attaque : dégâts, éventuelle destruction, puis contre-attaque du défenseur. */
    private ActionResult attack(Position targetPos, Unit target) {
        Unit attacker = getSelectedUnit();
        Position attackerPos = selectedPos;

        int dmg = attacker.computeDamageAgainst(target);
        target.takeDamage(dmg);
        log(describe(attacker) + " attaque " + describe(target) + " : -" + dmg + " PV.");

        boolean killed = !target.isAlive();
        if (killed) {
            units.remove(targetPos);
            log(describe(target) + " est détruit !");
        } else if (target.isInAttackRange(targetPos, attackerPos)) {
            int counter = target.computeDamageAgainst(attacker);
            attacker.takeDamage(counter);
            log(describe(target) + " contre-attaque : -" + counter + " PV.");
            if (!attacker.isAlive()) {
                units.remove(attackerPos);
                log(describe(attacker) + " est détruit !");
            }
        }
        attacker.markActed();
        clearSelection();
        afterAction();
        return killed ? ActionResult.KILLED : ActionResult.ATTACKED;
    }

    /** Vérifie la victoire après une action et passe le tour si toutes les unités ont agi. */
    private void afterAction() {
        checkVictory();
        if (!isGameOver() && !hasRemainingActions(currentPlayer)) {
            log("Toutes les unités du Joueur " + currentPlayer + " ont agi.");
            switchTurn();
        }
    }

    /** Passe au joueur suivant, réinitialise les unités et vérifie la capture du QG. */
    public void switchTurn() {
        if (isGameOver()) return;
        currentPlayer = (currentPlayer == 1) ? 2 : 1;
        clearSelection();
        units.values().forEach(Unit::resetTurn);

        // Capture du QG : une unité qui a tenu la case jusqu'au début de son tour gagne
        for (Map.Entry<Position, Unit> e : units.entrySet()) {
            if (e.getValue().getOwner() == currentPlayer
                    && e.getKey().equals(hq[currentPlayer == 1 ? 2 : 1])) {
                winner = currentPlayer;
                log("Le Joueur " + winner + " a capturé le QG adverse !");
                return;
            }
        }
        log("Tour du Joueur " + currentPlayer + ".");
    }

    /** Déclare un vainqueur si l'un des deux camps n'a plus aucune unité. */
    private void checkVictory() {
        if (winner != 0) return;
        boolean p1 = units.values().stream().anyMatch(u -> u.getOwner() == 1);
        boolean p2 = units.values().stream().anyMatch(u -> u.getOwner() == 2);
        if (!p2) winner = 1;
        else if (!p1) winner = 2;
        if (winner != 0) log("Le Joueur " + winner + " a éliminé toutes les unités adverses !");
    }

    /** Annule la sélection courante ainsi que les déplacements et cibles associés. */
    private void clearSelection() {
        selectedPos = null;
        validMoves = List.of();
        validTargets = List.of();
    }

    /** Description courte d'une unité pour les messages (ex. « Archer J1 »). */
    private String describe(Unit u) { return u.getName() + " J" + u.getOwner(); }

    /** Ajoute un message à la file d'événements. */
    private void log(String msg) { events.add(msg); }

    /** Renvoie les messages produits depuis le dernier appel, puis les efface. */
    public List<String> pollEvents() {
        List<String> copy = List.copyOf(events);
        events.clear();
        return copy;
    }

    // ---- Getters ----

    /** Vue non modifiable des unités, indexées par position. */
    public Map<Position, Unit> getUnits() { return Collections.unmodifiableMap(units); }

    /** Joueur dont c'est le tour (1 ou 2). */
    public int getCurrentPlayer() { return currentPlayer; }

    /** Vainqueur (1 ou 2), ou 0 si la partie est en cours. */
    public int getWinner() { return winner; }

    /** true si la partie est terminée. */
    public boolean isGameOver() { return winner != 0; }

    /** Position de l'unité sélectionnée, ou null. */
    public Position getSelectedPos() { return selectedPos; }

    /** Unité sélectionnée, ou null. */
    public Unit getSelectedUnit() { return selectedPos != null ? units.get(selectedPos) : null; }

    /** Cases où l'unité sélectionnée peut se déplacer. */
    public List<Position> getValidMoves() { return validMoves; }

    /** Cases ennemies que l'unité sélectionnée peut attaquer. */
    public List<Position> getValidTargets() { return validTargets; }
}
