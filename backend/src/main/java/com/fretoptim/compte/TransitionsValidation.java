package com.fretoptim.compte;

import com.fretoptim.common.ApiException;

/**
 * Règles de décision de l'admin sur une entreprise (CONCEPTION.md, section 6.1) :
 * EN_ATTENTE → VALIDE ou EN_ATTENTE → REFUSE (motif obligatoire). Toute autre décision est refusée (409).
 */
public final class TransitionsValidation {

    public static final int MOTIF_MAX = 1000;

    private TransitionsValidation() {
    }

    public static void verifierDecisionPossible(StatutValidation actuel) {
        if (actuel != StatutValidation.EN_ATTENTE) {
            throw ApiException.conflict("TRANSITION_INTERDITE",
                    "Décision impossible : l'entreprise n'est pas en attente (statut actuel : " + actuel + ").");
        }
    }

    /** Motif nettoyé ; 400 MOTIF_OBLIGATOIRE s'il est absent ou vide, 400 s'il est trop long. */
    public static String motifObligatoire(String motif) {
        if (motif == null || motif.isBlank()) {
            throw ApiException.badRequest("MOTIF_OBLIGATOIRE", "Le motif du refus est obligatoire.");
        }
        String nettoye = motif.trim();
        if (nettoye.length() > MOTIF_MAX) {
            throw ApiException.badRequest("MOTIF_TROP_LONG", "Le motif ne doit pas dépasser " + MOTIF_MAX + " caractères.");
        }
        return nettoye;
    }
}
