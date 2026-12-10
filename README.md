# SAÉ 3.01b — Jeu Tactique en Réseau Sécurisé (Groupe G)

Conception et développement d’une architecture **client-serveur TCP multi-threadée et sécurisée** (RSA + AES + authentification) en Java, à partir du jeu tactique local `tactic_java`.

## Structure modulaire du dépôt

```text
.
├── tactic_java/        # Base locale fournie (référence & tests initiaux)
├── src/
│   ├── commun/         # Modèle partagé (GameModel, Unit, UnitType, Position)
│   ├── protocole/      # Format des messages & codec (Message, ProtocolCodec)
│   ├── crypto/         # Outils RSA/AES, échange de clés, SecureChannel, AuthService
│   ├── serveur/        # Serveur TCP, handlers, matchmaking, sessions, persistance
│   └── client/         # Client TCP 2 threads, état client, CLI & GUI Swing
├── test/               # Tests unitaires et d'intégration
├── docs/               # PROTOCOLE.md, Rapport technique, manuels
└── sujet_SAE.pdf       # Sujet officiel de la SAÉ 3.01b
```

## Vérifier la base locale (`tactic_java`)

```bash
mkdir -p out
javac -d out tactic_java/*.java
java -cp out -ea GameModelTest
```

## Architecture des branches Git

- `main` : code stable validé (livraisons / jalons).
- `develop` : branche d’intégration commune.
- Branches de pôles (créées depuis `develop`) :
  - `MoteurServeur` : moteur côté serveur, sessions et sérialisation `STATE`
  - `ReseauServeur` : serveur TCP multi-clients, handlers, matchmaking, persistance
  - `Protocole` : spécification `PROTOCOLE.md` et codec `Message` / `ProtocolCodec`
  - `Cryptographie` : RSA/AES, échange de clé, `SecureChannel`, `AuthService`
  - `ClientServeur` : client TCP 2 threads, `ClientGameState`, CLI & GUI Swing

### Convention de branches & commits

- **Branches de tâches :** `<type>/<ID-tache>-<slug>` (ex: `feat/S1-1B-tactic-server`, `test/S2-2C-protocol-codec-test`, `docs/S1-2A-protocole-commandes`)
- **Commits :** `<type>(<scope>): <description concise>`
  - Exemples :
    - `feat(TacticServer.java): ajout du serveur TCP multi-clients`
    - `fix(ClientHandler.java): gestion propre de la deconnexion client`
    - `docs(PROTOCOLE.md): specification des commandes LOGIN et PLAY`
