package fr.kernelis.illico.securite.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * US-07 : fabrication des jetons d'activation. 32 octets aléatoires (256 bits) : impossibles à deviner,
 * même en essayant des milliards de fois. Seule l'empreinte SHA-256 est conservée en base ; un hachage
 * lent (Argon2) est inutile pour un secret aussi long et aléatoire.
 */
final class Jetons {

    private static final SecureRandom HASARD = new SecureRandom();

    private Jetons() {
    }

    /** Un jeton à placer dans un lien : Base64 sans remplissage, sûr dans une adresse. */
    static String nouveau() {
        byte[] octets = new byte[32];
        HASARD.nextBytes(octets);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }

    static String empreinte(String jeton) {
        try {
            byte[] condensat = MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(condensat);
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("SHA-256 est toujours disponible dans la JVM", absent);
        }
    }
}
