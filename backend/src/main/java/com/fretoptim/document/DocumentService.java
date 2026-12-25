package com.fretoptim.document;

import com.fretoptim.audit.JournalAuditService;
import com.fretoptim.common.ApiException;
import com.fretoptim.compte.Role;
import com.fretoptim.compte.StatutValidation;
import com.fretoptim.compte.TransitionsValidation;
import com.fretoptim.compte.Utilisateur;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/** Dépôt, consultation et validation des pièces justificatives. */
@Stateless
public class DocumentService {

    @PersistenceContext
    EntityManager em;

    @Inject
    StockageFichiers stockage;

    @Inject
    JournalAuditService audit;

    /** Fichier à renvoyer au téléchargement. */
    public record Fichier(Path chemin, String typeMime, String nomOriginal) {
    }

    /**
     * Dépôt d'une pièce pour l'entreprise de l'utilisateur. Le contenu a déjà été lu avec une limite de taille.
     * Une entreprise peut déposer avant d'être validée (c'est justement ce qui permet de la valider).
     */
    public DocumentDto deposer(long utilisateurId, Long typeDocumentId, String nomFichier, byte[] contenu) {
        Utilisateur u = utilisateur(utilisateurId);
        if (u.getEntreprise() == null) {
            throw ApiException.forbidden("ENTREPRISE_REQUISE", "Action réservée aux entreprises chargeurs ou transporteurs.");
        }
        if (typeDocumentId == null) {
            throw ApiException.badRequest("TYPE_DOCUMENT_REQUIS", "Le type de pièce est obligatoire.");
        }
        TypeDocument type = em.find(TypeDocument.class, typeDocumentId);
        if (type == null || !type.isActif()) {
            throw ApiException.badRequest("TYPE_DOCUMENT_INCONNU", "Ce type de pièce n'existe pas ou n'est plus actif.");
        }
        if (!type.getCible().depotDisponible()) {
            throw ApiException.badRequest("CIBLE_NON_DISPONIBLE",
                    "Les pièces de type " + type.getCible() + " se déposeront depuis la fiche concernée (prochains lots).");
        }
        if (contenu == null || contenu.length == 0) {
            throw ApiException.badRequest("FICHIER_VIDE", "Le fichier est vide.");
        }
        String nom = DetecteurTypeFichier.nettoyerNom(nomFichier);
        String mime = DetecteurTypeFichier.detecter(contenu, nom).orElseThrow(() -> ApiException.badRequest(
                "TYPE_FICHIER_INTERDIT", "Seuls les fichiers PDF, JPEG et PNG sont acceptés (extension et contenu doivent correspondre)."));

        String nomStockage = stockage.enregistrer(contenu);
        Document d = new Document(type, u.getEntreprise(), u, nom, nomStockage, mime, contenu.length);
        em.persist(d);
        em.flush();
        audit.enregistrer(u, "DEPOT_DOCUMENT", "DOCUMENT", d.getId(),
                type.getLibelle() + " : " + nom + " (" + contenu.length + " octets)");
        return DocumentDto.de(d);
    }

    public List<DocumentDto> mesDocuments(long utilisateurId) {
        Utilisateur u = utilisateur(utilisateurId);
        if (u.getEntreprise() == null) {
            return List.of();
        }
        return documentsEntreprise(u.getEntreprise().getId());
    }

    public List<DocumentDto> documentsEntreprise(long entrepriseId) {
        return em.createQuery("SELECT d FROM Document d JOIN FETCH d.type WHERE d.entreprise.id = :e"
                        + " ORDER BY d.dateDepot DESC, d.id DESC", Document.class)
                .setParameter("e", entrepriseId)
                .getResultStream().map(DocumentDto::de).toList();
    }

    /**
     * Libellés des pièces ENTREPRISE obligatoires sans document VALIDE. Information pour l'admin :
     * aucune règle n'impose ces pièces pour valider une entreprise tant qu'elle n'est pas confirmée.
     */
    public List<String> piecesObligatoiresManquantes(long entrepriseId) {
        return em.createQuery("SELECT t.libelle FROM TypeDocument t WHERE t.actif = true AND t.obligatoire = true"
                        + " AND t.cible = :cible AND NOT EXISTS (SELECT d FROM Document d WHERE d.type = t"
                        + " AND d.entreprise.id = :e AND d.statut = :valide) ORDER BY t.libelle", String.class)
                .setParameter("cible", CibleDocument.ENTREPRISE)
                .setParameter("e", entrepriseId)
                .setParameter("valide", StatutValidation.VALIDE)
                .getResultList();
    }

    /** Fichier d'un document : réservé à l'entreprise propriétaire et à l'admin (404 pour les autres). */
    public Fichier fichier(long utilisateurId, long documentId) {
        Utilisateur u = utilisateur(utilisateurId);
        Document d = em.find(Document.class, documentId);
        boolean autorise = d != null && (u.getRole() == Role.ADMIN
                || (u.getEntreprise() != null && u.getEntreprise().getId().equals(d.getEntreprise().getId())));
        if (!autorise) {
            throw ApiException.notFound("Document introuvable.");
        }
        Path chemin = stockage.chemin(d.getNomStockage());
        if (!Files.isRegularFile(chemin)) {
            throw ApiException.notFound("Le fichier de ce document est introuvable sur le serveur.");
        }
        return new Fichier(chemin, d.getTypeMime(), d.getNomOriginal());
    }

    public DocumentDto valider(long documentId, long adminId) {
        Document d = documentVerrouille(documentId);
        TransitionsValidation.verifierDecisionPossible(d.getStatut(), "le document");
        Utilisateur admin = admin(adminId);
        d.valider(admin, Instant.now());
        audit.enregistrer(admin, "VALIDATION_DOCUMENT", "DOCUMENT", d.getId(),
                d.getType().getLibelle() + " de " + d.getEntreprise().getRaisonSociale());
        return DocumentDto.de(d);
    }

    public DocumentDto refuser(long documentId, long adminId, String motifBrut) {
        String motif = TransitionsValidation.motifObligatoire(motifBrut);
        Document d = documentVerrouille(documentId);
        TransitionsValidation.verifierDecisionPossible(d.getStatut(), "le document");
        Utilisateur admin = admin(adminId);
        d.refuser(admin, motif, Instant.now());
        audit.enregistrer(admin, "REFUS_DOCUMENT", "DOCUMENT", d.getId(),
                d.getType().getLibelle() + " de " + d.getEntreprise().getRaisonSociale() + " — motif : " + motif);
        return DocumentDto.de(d);
    }

    private Document documentVerrouille(long id) {
        Document d = em.find(Document.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (d == null) {
            throw ApiException.notFound("Document introuvable.");
        }
        return d;
    }

    private Utilisateur utilisateur(long id) {
        Utilisateur u = em.find(Utilisateur.class, id);
        if (u == null) {
            throw ApiException.unauthorized("NON_AUTHENTIFIE", "Authentification requise : connectez-vous.");
        }
        return u;
    }

    private Utilisateur admin(long adminId) {
        Utilisateur admin = em.find(Utilisateur.class, adminId);
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("ACCES_INTERDIT", "Action réservée à l'administrateur.");
        }
        return admin;
    }
}
