import java.util.Scanner;

/** Version en mode terminal du jeu : le plateau est affiché en texte, les commandes sont saisies au clavier. */
public class TacticCli {

    /** Point d'entrée : affiche la légende puis enchaîne les parties tant que le joueur veut rejouer. */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        printLegend();
        while (playGame(scanner)) {
            System.out.println("\n=== Nouvelle partie ===");
        }
        scanner.close();
        System.out.println("Fin de partie.");
    }

    /** Joue une partie. Renvoie true si le joueur veut rejouer. */
    private static boolean playGame(Scanner scanner) {
        GameModel model = new GameModel();

        while (true) {
            printBoard(model);
            printStatus(model);

            System.out.print("\nCommande ('x y', 'end', 'abandon', 'q') > ");
            if (!scanner.hasNextLine()) return false; // Ctrl+D
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("q")) {
                return false;
            } else if (input.equalsIgnoreCase("end")) {
                model.switchTurn();
            } else if (input.equalsIgnoreCase("abandon")) {
                System.out.print("Joueur " + model.getCurrentPlayer() + ", abandonner ? (o/n) > ");
                if (scanner.hasNextLine() && scanner.nextLine().trim().equalsIgnoreCase("o")) {
                    model.resign();
                }
            } else {
                handleCoordinates(model, input);
            }

            model.pollEvents().forEach(e -> System.out.println("-> " + e));

            if (model.isGameOver()) {
                printBoard(model);
                System.out.println("\nVictoire du Joueur " + model.getWinner() + " !");
                System.out.print("Rejouer ? (o/n) > ");
                return scanner.hasNextLine() && scanner.nextLine().trim().equalsIgnoreCase("o");
            }
        }
    }

    /** Interprète une saisie « x y » comme un clic sur une case, avec validation du format et des limites. */
    private static void handleCoordinates(GameModel model, String input) {
        String[] parts = input.split("\\s+");
        if (parts.length != 2) {
            System.out.println("Commande inconnue.");
            return;
        }
        try {
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            if (x < 0 || x >= GameModel.GRID_SIZE || y < 0 || y >= GameModel.GRID_SIZE) {
                System.out.println("Coordonnées hors limites (0 à " + (GameModel.GRID_SIZE - 1) + ").");
                return;
            }
            GameModel.ActionResult r = model.handleTileClick(x, y);
            switch (r) {
                case INVALID -> System.out.println("Action impossible.");
                case DESELECTED -> System.out.println("Sélection annulée.");
                default -> { }
            }
        } catch (NumberFormatException e) {
            System.out.println("Format invalide. Entrez deux nombres séparés par un espace (ex: 1 0).");
        }
    }

    /** Affiche la légende : terrains, caractéristiques des unités (générées depuis UnitType), repères et actions. */
    private static void printLegend() {
        System.out.println("=== Advance Wars Médiéval - Mode Terminal (BUT2) ===");
        System.out.println("Terrain : . Plaine | F Forêt (coût 2) | ^ Montagne | ~ Eau | 1/2 QG");
        StringBuilder sb = new StringBuilder("Unités  : ");
        for (UnitType t : UnitType.values()) {
            sb.append(String.format("%c = %s (mvt %d, port %d-%d)%s  ", t.getSymbol(), t.getName(),
                    t.getMaxMove(), t.getMinRange(), t.getMaxRange(),
                    t.canAttackAfterMove() ? "" : " [pas d'attaque après déplacement]"));
        }
        System.out.println(sb);
        System.out.println("Repères : *case = déplacement | !C2 = cible | >C1 = sélectionné | f/q après l'unité = sur forêt/QG");
        System.out.println("Actions : cliquer 2x sur l'unité sélectionnée = attendre | 'abandon' = abandonner. Victoire : tenir le QG adverse jusqu'à son prochain tour, ou éliminer l'ennemi.");
    }

    /** Affiche le joueur courant, l'unité sélectionnée et la liste des unités du joueur avec leur état. */
    private static void printStatus(GameModel model) {
        System.out.println("\n--- Tour du Joueur " + model.getCurrentPlayer() + " ---");
        Unit sel = model.getSelectedUnit();
        Position selPos = model.getSelectedPos();
        if (sel != null) {
            System.out.println("Sélection : " + sel.getName() + " (PV " + sel.getHp() + ", portée "
                    + sel.getMinRange() + "-" + sel.getMaxRange() + ") en (" + selPos.x() + "," + selPos.y()
                    + ") sur " + model.terrainAt(selPos) + (sel.hasMoved() ? " [déjà déplacé]" : ""));
        } else {
            System.out.println("Aucune unité sélectionnée.");
        }
        StringBuilder sb = new StringBuilder("Vos unités : ");
        model.getUnits().forEach((pos, u) -> {
            if (u.getOwner() == model.getCurrentPlayer()) {
                sb.append(String.format("%c(%d,%d) PV%d%s  ", u.getSymbol(), pos.x(), pos.y(), u.getHp(),
                        u.hasActed() ? " terminé" : u.hasMoved() ? " déplacé" : ""));
            }
        });
        System.out.println(sb);
    }

    /** Dessine le plateau en texte : terrain, unités, déplacements possibles (*), cibles (!) et sélection (>). */
    private static void printBoard(GameModel model) {
        System.out.print("\n   ");
        for (int x = 0; x < GameModel.GRID_SIZE; x++) System.out.print(" " + x + "   ");
        System.out.println();

        for (int y = 0; y < GameModel.GRID_SIZE; y++) {
            System.out.print(y + "  ");
            for (int x = 0; x < GameModel.GRID_SIZE; x++) {
                Position pos = new Position(x, y);
                Unit u = model.getUnitAt(pos);
                GameModel.Terrain t = model.terrainAt(pos);

                if (u != null) {
                    char prefix = pos.equals(model.getSelectedPos()) ? '>'
                            : model.getValidTargets().contains(pos) ? '!' : ' ';
                    char under = switch (t) {
                        case FORET -> 'f';
                        case QG -> 'q';
                        default -> ' ';
                    };
                    System.out.printf("%c%c%d%c ", prefix, u.getSymbol(), u.getOwner(), under);
                } else {
                    char symbol = switch (t) {
                        case FORET -> 'F';
                        case MONTAGNE -> '^';
                        case EAU -> '~';
                        case QG -> (char) ('0' + model.hqOwnerAt(pos));
                        default -> '.';
                    };
                    System.out.printf("%c%c   ", model.getValidMoves().contains(pos) ? '*' : ' ', symbol);
                }
            }
            System.out.println();
        }
    }
}
