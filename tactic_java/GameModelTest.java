/** Tests sans dépendance : javac *.java && java -ea GameModelTest */
public class GameModelTest {
    private static int failures = 0;

    /** Affiche le résultat d'une vérification (OK / FAIL) et compte les échecs. */
    private static void check(boolean ok, String name) {
        System.out.println((ok ? "OK   " : "FAIL ") + name);
        if (!ok) failures++;
    }

    /** Raccourci pour créer une Position. */
    private static Position p(int x, int y) { return new Position(x, y); }

    /** Exécute tous les scénarios de test ; termine avec le code 1 si au moins un échoue. */
    public static void main(String[] args) {
        // Les obstacles bloquent le chemin, pas seulement la case d'arrivée
        GameModel m = new GameModel();
        m.clearUnits();
        Unit pik = m.addUnit(p(4, 5), UnitType.PIQUIER, 1);
        var moves = m.computeValidMoves(p(4, 5), pik);
        check(moves.contains(p(3, 5)) && moves.contains(p(3, 3)), "déplacement autour des obstacles");
        check(!moves.contains(p(4, 2)) && !moves.contains(p(5, 4)), "pas de téléportation par-dessus montagnes/eau");

        // Forêt = coût 2
        m = new GameModel();
        m.clearUnits();
        pik = m.addUnit(p(1, 2), UnitType.PIQUIER, 1);
        moves = m.computeValidMoves(p(1, 2), pik);
        check(moves.contains(p(2, 2)) && moves.contains(p(3, 2)) && !moves.contains(p(4, 2)), "coût de la forêt");

        // Les ennemis bloquent
        m = new GameModel();
        m.clearUnits();
        Unit cav = m.addUnit(p(0, 5), UnitType.CAVALIER, 1);
        m.addUnit(p(1, 5), UnitType.PIQUIER, 2);
        m.addUnit(p(0, 4), UnitType.PIQUIER, 2);
        m.addUnit(p(0, 6), UnitType.PIQUIER, 2);
        check(m.computeValidMoves(p(0, 5), cav).isEmpty(), "unités ennemies bloquantes");

        // Contre-attaque + dégâts proportionnels aux PV
        m = new GameModel();
        m.clearUnits();
        Unit p1 = m.addUnit(p(0, 5), UnitType.PIQUIER, 1);
        Unit c2 = m.addUnit(p(1, 5), UnitType.CAVALIER, 2);
        m.handleTileClick(0, 5);
        m.handleTileClick(1, 5);
        check(c2.getHp() == 2, "dégâts piquier > cavalier (8)");
        check(p1.getHp() == 9, "contre-attaque affaiblie (cavalier à 2 PV : 1 dégât)");

        // Archer : déplacement puis attaque à distance
        m = new GameModel();
        m.clearUnits();
        Unit a = m.addUnit(p(0, 5), UnitType.ARCHER, 1);
        m.addUnit(p(0, 9), UnitType.PIQUIER, 1);
        Unit e = m.addUnit(p(3, 5), UnitType.PIQUIER, 2);
        m.handleTileClick(0, 5);
        m.handleTileClick(1, 5);
        check(!a.hasActed() && m.getSelectedPos() != null && m.getSelectedPos().equals(p(1, 5)),
                "archer reste sélectionné après déplacement");
        m.handleTileClick(3, 5);
        check(e.getHp() == 1 && a.getHp() == Unit.MAX_HP,
                "archer attaque après déplacement (9 dégâts, pas de contre-attaque à distance 2)");

        // Archer : tir sur une case adjacente (avec contre-attaque)
        m = new GameModel();
        m.clearUnits();
        Unit a2 = m.addUnit(p(0, 5), UnitType.ARCHER, 1);
        Unit e2 = m.addUnit(p(1, 5), UnitType.PIQUIER, 2);
        m.handleTileClick(0, 5);
        m.handleTileClick(1, 5);
        check(e2.getHp() == 1 && a2.getHp() == 9, "archer attaque une case adjacente (et subit la contre-attaque)");

        // Cavalier : déplacement puis attaque
        m = new GameModel();
        m.clearUnits();
        m.addUnit(p(0, 5), UnitType.CAVALIER, 1);
        m.addUnit(p(0, 9), UnitType.PIQUIER, 1);
        Unit arch = m.addUnit(p(3, 5), UnitType.ARCHER, 2);
        m.handleTileClick(0, 5);
        m.handleTileClick(2, 5);
        check(m.getSelectedPos() != null && m.getSelectedPos().equals(p(2, 5)), "cavalier reste sélectionné après déplacement");
        m.handleTileClick(3, 5);
        check(arch.getHp() == 2, "cavalier attaque après déplacement");

        // Capture du QG
        m = new GameModel();
        m.clearUnits();
        m.addUnit(p(9, 9), UnitType.PIQUIER, 1);
        m.addUnit(p(5, 0), UnitType.PIQUIER, 2);
        m.switchTurn();
        check(!m.isGameOver(), "pas de victoire immédiate sur le QG");
        m.switchTurn();
        check(m.getWinner() == 1, "victoire après avoir tenu le QG un tour");

        // Abandon : l'adversaire du joueur courant gagne
        m = new GameModel();
        m.resign();
        check(m.isGameOver() && m.getWinner() == 2, "abandon du joueur 1 : victoire du joueur 2");

        // Rejouer : reset remet la partie à zéro
        m.reset();
        check(!m.isGameOver() && m.getCurrentPlayer() == 1 && m.getUnits().size() == 6, "reset : nouvelle partie");

        System.out.println(failures == 0 ? "\nTous les tests passent." : "\n" + failures + " test(s) en échec.");
        if (failures > 0) System.exit(1);
    }
}
