/** Une unité de la partie : type, propriétaire, PV et état d'action pour le tour en cours. */
public final class Unit {
    public static final int MAX_HP = 10;

    private final int id;
    private final UnitType type;
    private final int owner;
    private int hp = MAX_HP;
    private boolean moved = false;
    private boolean acted = false;

    /** Crée une unité à PV maximum (visibilité package : seul GameModel en crée). */
    Unit(int id, UnitType type, int owner) {
        this.id = id;
        this.type = type;
        this.owner = owner;
    }

    /** Identifiant unique de l'unité dans la partie. */
    public int getId() { return id; }

    /** Type de l'unité (Cavalier, Archer, Piquier). */
    public UnitType getType() { return type; }

    /** Numéro du joueur propriétaire (1 ou 2). */
    public int getOwner() { return owner; }

    /** Points de vie restants. */
    public int getHp() { return hp; }

    /** true tant que l'unité a des PV. */
    public boolean isAlive() { return hp > 0; }

    /** true si l'unité s'est déjà déplacée ce tour. */
    public boolean hasMoved() { return moved; }

    /** true si l'unité a terminé son action pour ce tour. */
    public boolean hasActed() { return acted; }

    /** Nom du type d'unité. */
    public String getName() { return type.getName(); }

    /** Symbole du type d'unité. */
    public char getSymbol() { return type.getSymbol(); }

    /** Points de mouvement maximum. */
    public int getMaxMove() { return type.getMaxMove(); }

    /** Portée minimale d'attaque. */
    public int getMinRange() { return type.getMinRange(); }

    /** Portée maximale d'attaque. */
    public int getMaxRange() { return type.getMaxRange(); }

    /** Vérifie si la case cible est à portée depuis la case de départ (distance de Manhattan). */
    public boolean isInAttackRange(Position from, Position target) {
        int d = from.manhattanDistance(target);
        return d >= type.getMinRange() && d <= type.getMaxRange();
    }

    /** Multiplicateur d'efficacité de cette unité contre la cible (triangle d'efficacité). */
    public double getEffectivenessAgainst(Unit target) {
        return type.effectivenessAgainst(target.type);
    }

    /** Dégâts proportionnels aux PV restants de l'attaquant (minimum 1). */
    public int computeDamageAgainst(Unit target) {
        double raw = type.getBaseDamage() * getEffectivenessAgainst(target) * hp / MAX_HP;
        return Math.max(1, (int) Math.round(raw));
    }

    /** Retire des PV à l'unité (sans descendre sous 0). */
    void takeDamage(int amount) { hp = Math.max(0, hp - amount); }

    /** Marque l'unité comme déplacée ce tour. */
    void markMoved() { moved = true; }

    /** Marque l'action de l'unité comme terminée pour ce tour. */
    void markActed() { acted = true; }

    /** Réinitialise l'état de déplacement et d'action au début d'un tour. */
    void resetTurn() { moved = false; acted = false; }
}
