package com.fretoptim.referentiel;

import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;
import java.util.List;

/** GET /api/cities : villes actives (public, utile dès l'inscription). */
@Path("/cities")
@RequestScoped
@PermitAll
@Produces(MediaType.APPLICATION_JSON)
public class VilleResource {

    public record VilleDto(Long id, String nom, BigDecimal latitude, BigDecimal longitude) {
    }

    @PersistenceContext
    EntityManager em;

    @GET
    public List<VilleDto> lister() {
        return em.createQuery("SELECT v FROM Ville v WHERE v.actif = true ORDER BY v.nom", Ville.class)
                .getResultStream()
                .map(v -> new VilleDto(v.getId(), v.getNom(), v.getLatitude(), v.getLongitude()))
                .toList();
    }
}
