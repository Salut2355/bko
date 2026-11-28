# CAP SAVOIR MANAGER (Android)

Application Android de gestion locale du centre éducatif **CAP SAVOIR** (Yopougon Siporex), développée en Kotlin et Jetpack Compose avec persistance locale Room.

## Fonctionnalités principales

- **Tableau de bord** : indicateurs clés en temps réel (élèves actifs, paiements reçus, dépenses, trésorerie nette déclarée), répartition par groupes, échéances proches et activité récente.
- **Élèves** : ajout, modification, archivage/restauration, recherche et filtres par niveau, groupe et statut, fiche individuelle détaillée (historique des niveaux, présences et paiements), sauvegarde JSON complète, export CSV et restauration vérifiée.
- **Groupes et formations** : consultation des groupes (`G1`, `G2`, `G3` et anciens libellés), horaires et liste interactive des élèves.
- **Présences** : sélection de séance avec contrôle des jours programmés, saisie des statuts (`Présent`, `Absent`, `Retard`, `Excusé`) et motifs, conservation des anciens élèves et historique des corrections.
- **Finances et opérations** : préparation des échéances mensuelles et d'inscription, rapprochement manuel des anciens élèves, encaissements (espèces et mobile money avec contrôle de référence et reçu papier), remboursements, application de crédits, dépenses, autres entrées, prospects et impression/export de reçus numériques.

## Compilation

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```
