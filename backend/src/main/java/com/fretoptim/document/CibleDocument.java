package com.fretoptim.document;

/** Ce que concerne une pièce justificative (CONCEPTION.md, section 4.1). */
public enum CibleDocument {
    ENTREPRISE,
    CHAUFFEUR,
    CAMION,
    MARCHANDISE;

    /** Cibles pour lesquelles un dépôt est possible à ce stade (les autres arrivent avec la flotte et les demandes). */
    public boolean depotDisponible() {
        return this == ENTREPRISE;
    }
}
