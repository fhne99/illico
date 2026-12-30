package fr.kernelis.illico.securite.config;

import fr.kernelis.illico.securite.application.ControleDesSessions;
import java.time.Clock;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
// Permet de réserver chaque point d'entrée à un rôle, dans son propre module (@PreAuthorize)
@EnableMethodSecurity
public class SecurityConfig {

    /** Paramètres Argon2id recommandés par l'OWASP : 19 Mio de mémoire, 2 itérations, 1 fil d'exécution. */
    private static final int ARGON2_SEL_OCTETS = 16;
    private static final int ARGON2_EMPREINTE_OCTETS = 32;
    private static final int ARGON2_PARALLELISME = 1;
    private static final int ARGON2_MEMOIRE_KIO = 19_456;
    private static final int ARGON2_ITERATIONS = 2;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository depotContexte,
                                           ControleDesSessions controleDesSessions) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/connexion", "/api/auth/second-facteur").permitAll()
                // US-07 : l'activation se fait avant toute connexion ; le jeton du lien en tient lieu
                .requestMatchers(HttpMethod.POST, "/api/activation", "/api/activation/invitation").permitAll()
                // La page d'erreur doit rester accessible, sinon une erreur 400 deviendrait une 401
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated())
            // La session connectée est conservée côté serveur ; le navigateur ne reçoit qu'un cookie de session
            .securityContext(contexte -> contexte.securityContextRepository(depotContexte))
            // US-07 : une session dont le compte a été désactivé, ou a changé de rôle, est fermée
            .addFilterBefore(new SessionDUnCompteFermeFilter(controleDesSessions), AuthorizationFilter.class)
            // Jeton CSRF dans un cookie lisible par Angular, qui le renvoie dans l'en-tête X-XSRF-TOKEN
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            // Déconnexion côté serveur : la session est invalidée, pas seulement le cookie effacé
            .logout(deconnexion -> deconnexion
                .logoutUrl("/api/auth/deconnexion")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                .deleteCookies("JSESSIONID"))
            // Une API consommée par l'application Angular répond 401, sans redirection vers une page de connexion
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

    @Bean
    SecurityContextRepository depotContexteSecurite() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Hachage Argon2id. L'encodeur « délégant » préfixe chaque empreinte de son algorithme ({argon2}) :
     * si l'algorithme change un jour, les anciens mots de passe restent vérifiables pendant la migration.
     */
    @Bean
    PasswordEncoder encodeurDeMotsDePasse() {
        Argon2PasswordEncoder argon2 = new Argon2PasswordEncoder(
            ARGON2_SEL_OCTETS, ARGON2_EMPREINTE_OCTETS, ARGON2_PARALLELISME, ARGON2_MEMOIRE_KIO, ARGON2_ITERATIONS);
        return new DelegatingPasswordEncoder("argon2", Map.of("argon2", argon2));
    }

    /** Horloge injectée plutôt qu'Instant.now() : le temps devient remplaçable dans les tests. */
    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }
}
