package com.fretoptim.admin;

import com.fretoptim.common.ApiException;
import com.fretoptim.common.PageDto;
import com.fretoptim.compte.Role;
import com.fretoptim.compte.StatutValidation;
import com.fretoptim.securite.Appelant;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonReader;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;
import java.io.StringReader;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

/** Validation des entreprises par l'administrateur (CONCEPTION.md, section 8.6). */
@Path("/admin/companies")
@RequestScoped
@RolesAllowed(Role.N_ADMIN)
@Produces(MediaType.APPLICATION_JSON)
public class AdminEntrepriseResource {

    @Inject
    ValidationEntrepriseService service;

    @Context
    SecurityContext securite;

    /** GET /api/admin/companies?statut=EN_ATTENTE&page=0&size=20 (statut facultatif). */
    @GET
    public PageDto<EntrepriseAdminDto> lister(@QueryParam("statut") String statut,
                                              @QueryParam("page") @DefaultValue("0") int page,
                                              @QueryParam("size") @DefaultValue("20") int size) {
        return service.lister(statut(statut), page, size);
    }

    @GET
    @Path("/{id}")
    public EntrepriseAdminDto detail(@PathParam("id") long id) {
        return service.detail(id);
    }

    @POST
    @Path("/{id}/validate")
    public EntrepriseAdminDto valider(@PathParam("id") long id) {
        return service.valider(id, Appelant.id(securite));
    }

    /**
     * Corps attendu : {"motif": "..."}. Le corps est lu comme texte pour qu'un appel sans corps
     * (ou sans Content-Type) aboutisse à 400 MOTIF_OBLIGATOIRE plutôt qu'à 415.
     */
    @POST
    @Path("/{id}/reject")
    public EntrepriseAdminDto refuser(@PathParam("id") long id, String corps) {
        return service.refuser(id, Appelant.id(securite), motif(corps));
    }

    private static String motif(String corps) {
        if (corps == null || corps.isBlank()) {
            return null;
        }
        try (JsonReader reader = Json.createReader(new StringReader(corps))) {
            JsonValue valeur = reader.readObject().get("motif");
            return valeur instanceof JsonString s ? s.getString() : null;
        } catch (JsonException | IllegalStateException e) {
            throw ApiException.badRequest("JSON_INVALIDE", "Le corps doit être de la forme {\"motif\": \"...\"}.");
        }
    }

    private static StatutValidation statut(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return StatutValidation.valueOf(valeur.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("STATUT_INCONNU", "Statut inconnu : utiliser EN_ATTENTE, VALIDE ou REFUSE.");
        }
    }
}
