package fr.kernelis.illico.securite.config;

import fr.kernelis.illico.securite.application.ControleDesSessions;
import fr.kernelis.illico.securite.application.UtilisateurConnecte;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * US-07, critère 2 : si le compte de la session a été désactivé, ou son rôle changé, depuis la connexion,
 * la session est fermée et la requête refusée (401). L'application Angular ramène alors à la connexion,
 * où un compte désactivé est refusé. Sans ce filtre, l'accès durerait jusqu'à l'expiration de la session.
 * <p>
 * Pas un @Component : Spring Boot l'enregistrerait aussi comme filtre de servlet, et il passerait deux fois.
 */
class SessionDUnCompteFermeFilter extends OncePerRequestFilter {

    private final ControleDesSessions controle;

    SessionDUnCompteFermeFilter(ControleDesSessions controle) {
        this.controle = controle;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
        throws ServletException, IOException {
        Authentication session = SecurityContextHolder.getContext().getAuthentication();
        if (session != null && session.getPrincipal() instanceof UtilisateurConnecte compte
            && !controle.resteValide(compte)) {
            HttpSession ouverte = requete.getSession(false);
            if (ouverte != null) {
                ouverte.invalidate();
            }
            SecurityContextHolder.clearContext();
            reponse.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        suite.doFilter(requete, reponse);
    }
}
