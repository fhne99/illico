package fr.kernelis.illico.patrimoine.domain.importation;

/** L'export entier est inexploitable (en-tête absent ou différent du format convenu) : rien n'est importé. */
public class ExportIllisibleException extends RuntimeException {

    public ExportIllisibleException(String motif) {
        super(motif);
    }
}
