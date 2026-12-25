package com.fretoptim.document;

import java.time.Instant;

/** Pièce justificative telle que vue par son entreprise et par l'admin (jamais de chemin de stockage). */
public record DocumentDto(
        Long id,
        Long typeDocumentId,
        String typeCode,
        String typeLibelle,
        String nomOriginal,
        String typeMime,
        long tailleOctets,
        String statut,
        Instant dateDepot,
        String deposant,
        Instant dateDecision,
        String validateur,
        String motif
) {

    static DocumentDto de(Document d) {
        return new DocumentDto(d.getId(), d.getType().getId(), d.getType().getCode(), d.getType().getLibelle(),
                d.getNomOriginal(), d.getTypeMime(), d.getTailleOctets(), d.getStatut().name(), d.getDateDepot(),
                d.getDeposant() == null ? null : d.getDeposant().getEmail(),
                d.getDateDecision(),
                d.getValidateur() == null ? null : d.getValidateur().getEmail(),
                d.getMotif());
    }
}
