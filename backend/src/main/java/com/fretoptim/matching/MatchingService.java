package com.fretoptim.matching;

import com.fretoptim.common.ApiException;
import com.fretoptim.compte.Role;
import com.fretoptim.compte.Utilisateur;
import com.fretoptim.config.AppConfig;
import com.fretoptim.demande.DemandeDtos.DemandeDto;
import com.fretoptim.demande.DemandeTransport;
import com.fretoptim.demande.ReglesDemande;
import com.fretoptim.demande.StatutDemande;
import com.fretoptim.document.DocumentService;
import com.fretoptim.flotte.Camion;
import com.fretoptim.flotte.Disponibilite;
import com.fretoptim.flotte.EtatCamion;
import com.fretoptim.matching.MoteurMatching.Evaluation;
import com.fretoptim.matching.MoteurMatching.Periode;
import com.fretoptim.mission.Mission;
import com.fretoptim.mission.StatutMission;
import com.fretoptim.referentiel.TypeCamion;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Charge les données depuis la base et applique le {@link MoteurMatching}. */
@Stateless
public class MatchingService {

    @PersistenceContext
    EntityManager em;

    @Inject
    DocumentService documents;

    /** Résultat expliqué pour un camion. */
    public record EvaluationDto(Long camionId, String immatriculation, String typeCamion, BigDecimal capaciteKg,
                                String entreprise, boolean compatible, Long disponibiliteId,
                                List<MoteurMatching.Critere> criteres) {
    }

    public record ResultatMatching(DemandeDto demande, List<EvaluationDto> evaluations) {
    }

    public record DemandeCompatibleDto(DemandeDto demande, List<EvaluationDto> camionsCompatibles) {
    }

    /**
     * GET /api/matching/requests/{id} :
     * - transporteur : ses camions, pour une demande PUBLIEE (sinon 404) ;
     * - admin : tous les camions, quel que soit le statut.
     */
    public ResultatMatching evaluer(long utilisateurId, long demandeId) {
        Utilisateur u = em.find(Utilisateur.class, utilisateurId);
        DemandeTransport d = em.find(DemandeTransport.class, demandeId);
        if (d == null) {
            throw ApiException.notFound("Demande introuvable.");
        }
        List<Camion> camions;
        if (u.getRole() == Role.ADMIN) {
            camions = em.createQuery("SELECT c FROM Camion c ORDER BY c.immatriculation", Camion.class).getResultList();
        } else if (u.getRole() == Role.TRANSPORTEUR) {
            if (!ouverteAuxOffres(d)) {
                throw ApiException.notFound("Demande introuvable ou plus ouverte aux offres.");
            }
            camions = camionsDe(u.getEntreprise().getId());
        } else {
            throw ApiException.forbidden("ACCES_INTERDIT", "Action réservée aux transporteurs et à l'administrateur.");
        }
        return new ResultatMatching(DemandeDto.de(d), evaluerCamions(d, camions));
    }

    /** Demandes PUBLIEE (non échues) pour lesquelles au moins un camion du transporteur est compatible. */
    public List<DemandeCompatibleDto> demandesCompatibles(long utilisateurId, Long villeDepartId, LocalDate dateChargement,
                                                          Long typeCamionId, BigDecimal poidsMaxKg) {
        Utilisateur u = em.find(Utilisateur.class, utilisateurId);
        if (u == null || u.getRole() != Role.TRANSPORTEUR || u.getEntreprise() == null) {
            throw ApiException.forbidden("ACCES_INTERDIT", "Action réservée aux transporteurs.");
        }
        List<Camion> camions = camionsDe(u.getEntreprise().getId());
        if (camions.isEmpty()) {
            return List.of();
        }
        List<DemandeTransport> demandes = em.createQuery("SELECT d FROM DemandeTransport d WHERE d.statut = :s"
                        + " AND d.dateExpiration > :maintenant ORDER BY d.dateChargement, d.id", DemandeTransport.class)
                .setParameter("s", StatutDemande.PUBLIEE)
                .setParameter("maintenant", Instant.now())
                .getResultList();
        List<DemandeCompatibleDto> resultat = new ArrayList<>();
        for (DemandeTransport d : demandes) {
            if (villeDepartId != null && !Objects.equals(d.getVilleDepart().getId(), villeDepartId)) continue;
            if (dateChargement != null && !d.getDateChargement().equals(dateChargement)) continue;
            if (poidsMaxKg != null && d.getPoidsKg().compareTo(poidsMaxKg) > 0) continue;
            List<EvaluationDto> compatibles = evaluerCamions(d, camions).stream()
                    .filter(EvaluationDto::compatible)
                    .filter(e -> typeCamionId == null || camions.stream()
                            .anyMatch(c -> c.getId().equals(e.camionId()) && c.getType().getId().equals(typeCamionId)))
                    .toList();
            if (!compatibles.isEmpty()) {
                resultat.add(new DemandeCompatibleDto(DemandeDto.de(d), compatibles));
            }
        }
        return resultat;
    }

    /** Entreprises de transport ayant au moins un camion compatible (notification « nouvelle demande compatible »). */
    public Set<com.fretoptim.compte.Entreprise> entreprisesCompatibles(DemandeTransport d) {
        List<Camion> camions = em.createQuery("SELECT c FROM Camion c WHERE c.etat = :actif", Camion.class)
                .setParameter("actif", EtatCamion.ACTIF).getResultList();
        Set<com.fretoptim.compte.Entreprise> resultat = new java.util.LinkedHashSet<>();
        MoteurMatching.Demande demande = versDemande(d);
        for (Camion c : camions) {
            if (!resultat.contains(c.getEntreprise())
                    && MoteurMatching.evaluer(demande, versCamion(c, d), AppConfig.aujourdhui()).compatible()) {
                resultat.add(c.getEntreprise());
            }
        }
        return resultat;
    }

    /** Évaluation d'un seul camion (utilisée à l'envoi d'une offre). */
    public Evaluation evaluerCamion(DemandeTransport d, Camion c) {
        return MoteurMatching.evaluer(versDemande(d), versCamion(c, d), AppConfig.aujourdhui());
    }

    /** Une demande reçoit des offres tant qu'elle est PUBLIEE et que la fin du jour de chargement n'est pas passée. */
    public static boolean ouverteAuxOffres(DemandeTransport d) {
        return d.getStatut() == StatutDemande.PUBLIEE && !ReglesDemande.estEchue(d.getDateExpiration(), Instant.now());
    }

    // ------------------------------------------------------------------ conversion vers le moteur

    private List<EvaluationDto> evaluerCamions(DemandeTransport d, List<Camion> camions) {
        MoteurMatching.Demande demande = versDemande(d);
        LocalDate aujourdhui = AppConfig.aujourdhui();
        return camions.stream().map(c -> {
            Evaluation e = MoteurMatching.evaluer(demande, versCamion(c, d), aujourdhui);
            return new EvaluationDto(c.getId(), c.getImmatriculation(), c.getType().getLibelle(), c.getCapaciteKg(),
                    c.getEntreprise().getRaisonSociale(), e.compatible(), e.disponibiliteId(), e.criteres());
        }).sorted((a, b) -> Boolean.compare(b.compatible(), a.compatible())).toList();
    }

    private static MoteurMatching.Demande versDemande(DemandeTransport d) {
        Set<Long> types = d.getCategorie().getTypesCamion().stream()
                .filter(TypeCamion::isActif).map(TypeCamion::getId).collect(Collectors.toSet());
        return new MoteurMatching.Demande(d.getCategorie().getId(), types,
                d.getTypeCamionRequis() == null ? null : d.getTypeCamionRequis().getId(),
                d.getPoidsKg(), d.getVolumeM3(), d.getVilleDepart().getId(), d.getVilleArrivee().getId(),
                d.getDateChargement(), d.getDateLivraisonSouhaitee());
    }

    private MoteurMatching.Camion versCamion(Camion c, DemandeTransport demande) {
        List<MoteurMatching.Dispo> dispos = em.createQuery(
                        "SELECT d FROM Disponibilite d WHERE d.camion = :c ORDER BY d.dateDebut, d.id", Disponibilite.class)
                .setParameter("c", c).getResultStream()
                .map(d -> new MoteurMatching.Dispo(d.getId(), d.getVilleDepart().getId(),
                        d.getVilleDestination() == null ? null : d.getVilleDestination().getId(),
                        d.getDateDebut(), d.getDateFin(), d.getCapaciteDisponibleKg()))
                .toList();
        return new MoteurMatching.Camion(c.getId(), c.getType().getId(), c.getType().getLibelle(), c.getCapaciteKg(),
                c.getVolumeM3(), c.getEtat() == EtatCamion.ACTIF, c.getEntreprise().estValidee(),
                documents.piecesManquantesCamion(c.getId()), dispos, periodesReservees(c, demande));
    }

    /** Périodes réservées par les missions non annulées du camion (RM3). */
    private List<Periode> periodesReservees(Camion c, DemandeTransport demandeEvaluee) {
        return em.createQuery("SELECT m FROM Mission m WHERE m.camion = :c AND m.statut <> :annulee", Mission.class)
                .setParameter("c", c).setParameter("annulee", StatutMission.ANNULEE).getResultStream()
                .filter(m -> !m.getDemande().getId().equals(demandeEvaluee.getId()))
                .map(m -> new Periode(m.getDateDebut(), m.getDateFin())).toList();
    }

    private List<Camion> camionsDe(long entrepriseId) {
        return em.createQuery("SELECT c FROM Camion c WHERE c.entreprise.id = :e ORDER BY c.immatriculation", Camion.class)
                .setParameter("e", entrepriseId).getResultList();
    }
}
