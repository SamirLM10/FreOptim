package com.fretoptim.common;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Toute erreur imprévue : 500 avec un message générique ; le détail reste dans les logs du serveur. */
@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(UnexpectedExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable e) {
        // Une ApiException levée dans un EJB peut arriver enveloppée : on la retrouve.
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ApiException api) {
                return new ApiExceptionMapper().toResponse(api);
            }
        }
        LOG.log(Level.SEVERE, "Erreur interne non prévue", e);
        return Response.status(500)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse("ERREUR_INTERNE", "Erreur interne du serveur."))
                .build();
    }
}
