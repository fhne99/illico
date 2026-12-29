package fr.kernelis.illico.demandes.domain.statut;

/**
 * Pattern State : chaque statut de la demande est un objet qui sait quelles actions il autorise
 * et vers quel statut elles mènent. Une action interdite lève {@link TransitionInterditeException}.
 * La demande délègue à son statut courant, sans aucun test sur le statut dans ses propres méthodes.
 *
 * <pre>
 * Nouvelle ──qualifier──▶ Qualifiée ──planifier──▶ Planifiée ──démarrer──▶ En cours
 *                            ▲  ▲                     │                       │
 *                            │  └──signaler absence───┘                       │
 *                            └────────────terminer (il reste des interventions)┘
 *                                                     terminer (dernière) ──▶ Terminée ──clôturer──▶ Close
 * </pre>
 * Ajouter une intervention est possible de Qualifiée à En cours ; depuis Terminée, cela rouvre la demande.
 */
public sealed interface StatutDemande {

    StatutDemande NOUVELLE = new Nouvelle();
    StatutDemande QUALIFIEE = new Qualifiee();
    StatutDemande PLANIFIEE = new Planifiee();
    StatutDemande EN_COURS = new EnCours();
    StatutDemande TERMINEE = new Terminee();
    StatutDemande CLOSE = new Close();

    /** Libellé affiché au locataire et aux gestionnaires. */
    String libelle();

    /** Code stable, enregistré en base et échangé avec l'application : il ne change jamais. */
    default String code() {
        return switch (this) {
            case Nouvelle n -> "NOUVELLE";
            case Qualifiee q -> "QUALIFIEE";
            case Planifiee p -> "PLANIFIEE";
            case EnCours e -> "EN_COURS";
            case Terminee t -> "TERMINEE";
            case Close c -> "CLOSE";
        };
    }

    static StatutDemande depuisCode(String code) {
        return switch (code) {
            case "NOUVELLE" -> NOUVELLE;
            case "QUALIFIEE" -> QUALIFIEE;
            case "PLANIFIEE" -> PLANIFIEE;
            case "EN_COURS" -> EN_COURS;
            case "TERMINEE" -> TERMINEE;
            case "CLOSE" -> CLOSE;
            case null, default -> throw new IllegalArgumentException("Statut de demande inconnu : " + code);
        };
    }

    default StatutDemande qualifier() {
        throw new TransitionInterditeException(this, "être qualifiée");
    }

    default StatutDemande ajouterIntervention() {
        throw new TransitionInterditeException(this, "recevoir une nouvelle intervention");
    }

    default StatutDemande planifier() {
        throw new TransitionInterditeException(this, "planifier une intervention");
    }

    default StatutDemande demarrer() {
        throw new TransitionInterditeException(this, "démarrer une intervention");
    }

    /** @param derniere vrai si l'intervention terminée était la dernière de la demande */
    default StatutDemande terminerIntervention(boolean derniere) {
        throw new TransitionInterditeException(this, "terminer une intervention");
    }

    default StatutDemande signalerAbsence() {
        throw new TransitionInterditeException(this, "signaler une absence au rendez-vous");
    }

    default StatutDemande cloturer() {
        throw new TransitionInterditeException(this, "être clôturée");
    }

    /** Saisie, en attente de qualification par un gestionnaire. */
    record Nouvelle() implements StatutDemande {
        @Override
        public String libelle() {
            return "Nouvelle";
        }

        @Override
        public StatutDemande qualifier() {
            return QUALIFIEE;
        }
    }

    /** Qualifiée : une intervention est à planifier (ou toutes sont à créer). */
    record Qualifiee() implements StatutDemande {
        @Override
        public String libelle() {
            return "Qualifiée";
        }

        @Override
        public StatutDemande qualifier() {
            return QUALIFIEE;
        }

        @Override
        public StatutDemande ajouterIntervention() {
            return QUALIFIEE;
        }

        @Override
        public StatutDemande planifier() {
            return PLANIFIEE;
        }
    }

    /** Un rendez-vous est fixé pour l'intervention en cours de la chaîne. */
    record Planifiee() implements StatutDemande {
        @Override
        public String libelle() {
            return "Planifiée";
        }

        @Override
        public StatutDemande ajouterIntervention() {
            return PLANIFIEE;
        }

        /** Reprogrammer le rendez-vous. */
        @Override
        public StatutDemande planifier() {
            return PLANIFIEE;
        }

        @Override
        public StatutDemande demarrer() {
            return EN_COURS;
        }

        @Override
        public StatutDemande signalerAbsence() {
            return QUALIFIEE;
        }
    }

    /** Le technicien est sur place. */
    record EnCours() implements StatutDemande {
        @Override
        public String libelle() {
            return "En cours";
        }

        @Override
        public StatutDemande ajouterIntervention() {
            return EN_COURS;
        }

        @Override
        public StatutDemande terminerIntervention(boolean derniere) {
            return derniere ? TERMINEE : QUALIFIEE;
        }
    }

    /** Toutes les interventions sont terminées ; la clôture confirme la résolution. */
    record Terminee() implements StatutDemande {
        @Override
        public String libelle() {
            return "Terminée";
        }

        /** Un problème oublié rouvre la demande plutôt que d'en créer une autre. */
        @Override
        public StatutDemande ajouterIntervention() {
            return QUALIFIEE;
        }

        @Override
        public StatutDemande cloturer() {
            return CLOSE;
        }
    }

    /** Résolue et close : plus aucune modification. */
    record Close() implements StatutDemande {
        @Override
        public String libelle() {
            return "Close";
        }
    }
}
