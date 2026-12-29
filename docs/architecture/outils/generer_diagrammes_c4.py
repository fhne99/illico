"""Génère les diagrammes d'architecture d'Illico en SVG, dans un style commun :
les quatre niveaux C4, les deux schémas de la modélisation DDD
et le diagramme de séquence de la connexion.

Usage : python generer_diagrammes_c4.py <dossier de sortie>
"""
import sys
from pathlib import Path
from xml.sax.saxutils import escape

# Couleurs de la notation C4, assombries pour un contraste WCAG AA
PERSONNE = "#08427b"
SYSTEME = "#1168bd"
BORD = "#0b4884"
COMPOSANT = "#85bbf0"
EXTERNE = "#6b6b6b"
TRAIT = "#707070"
TEXTE_TRAIT = "#404040"
FONCE = "#0b1f33"
BLANC = "#ffffff"
POLICE = "'Segoe UI', 'Open Sans', Arial, sans-serif"
MONO = "Consolas, 'DejaVu Sans Mono', monospace"


class Diagramme:
    def __init__(self, largeur, hauteur, titre, description):
        self.w, self.h = largeur, hauteur
        self.out = [
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {largeur} {hauteur}" width="{largeur}" '
            f'height="{hauteur}" font-family="{POLICE}" role="img" aria-labelledby="titre desc">',
            f'<title id="titre">{escape(titre)}</title>',
            f'<desc id="desc">{escape(description)}</desc>',
            '<defs>'
            f'<marker id="fleche" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto">'
            f'<path d="M0 0L10 5L0 10z" fill="{TRAIT}"/></marker>'
            f'<marker id="triangle" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto">'
            f'<path d="M0 0L12 6L0 12z" fill="{BLANC}" stroke="{TRAIT}" stroke-width="1.2"/></marker>'
            f'<marker id="losange" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto">'
            f'<path d="M1 5L8 1L15 5L8 9z" fill="{TRAIT}"/></marker>'
            '</defs>',
            f'<rect width="{largeur}" height="{hauteur}" fill="{BLANC}"/>',
        ]

    # --- primitives -------------------------------------------------------
    def texte(self, x, y, s, taille=12, gras=False, couleur=BLANC, ancre="middle", italique=False, police=None):
        famille = f' font-family="{police}"' if police else ""
        self.out.append(
            f'<text x="{x}" y="{y}" font-size="{taille}" font-weight="{"bold" if gras else "normal"}" '
            f'font-style="{"italic" if italique else "normal"}" fill="{couleur}" text-anchor="{ancre}"{famille}>'
            f"{escape(s)}</text>"
        )

    def bloc_texte(self, cx, y, nom, techno, lignes, couleur=BLANC):
        self.texte(cx, y, nom, 15, True, couleur)
        self.texte(cx, y + 17, techno, 10.5, couleur=couleur)
        for i, ligne in enumerate(lignes):
            self.texte(cx, y + 40 + i * 16, ligne, 11.5, couleur=couleur)

    def chemin(self, points, pointille=True, fin="fleche", debut=None, epaisseur=1.4):
        d = "M" + " L".join(f"{x} {y}" for x, y in points)
        tirets = ' stroke-dasharray="7 5"' if pointille else ""
        marque_fin = f' marker-end="url(#{fin})"' if fin else ""
        marque_debut = f' marker-start="url(#{debut})"' if debut else ""
        self.out.append(
            f'<path d="{d}" fill="none" stroke="{TRAIT}" stroke-width="{epaisseur}"{tirets}{marque_fin}{marque_debut}/>'
        )

    def fleche(self, x1, y1, x2, y2):
        self.chemin([(x1, y1), (x2, y2)])

    def etiquette(self, cx, y, lignes, techno=None):
        toutes = lignes + ([techno] if techno else [])
        hauteur = 14 * len(toutes) + 2
        largeur = max(len(l) for l in toutes) * 6.4 + 12
        self.out.append(f'<rect x="{cx - largeur / 2}" y="{y - 12}" width="{largeur}" height="{hauteur}" fill="{BLANC}"/>')
        for i, ligne in enumerate(lignes):
            self.texte(cx, y + i * 14, ligne, 11, True, TEXTE_TRAIT)
        if techno:
            self.texte(cx, y + len(lignes) * 14, techno, 10, couleur=TEXTE_TRAIT)

    # --- formes C4 --------------------------------------------------------
    def personne(self, cx, haut, nom, lignes):
        self.out.append(f'<circle cx="{cx}" cy="{haut + 32}" r="32" fill="{PERSONNE}"/>')
        self.out.append(f'<rect x="{cx - 110}" y="{haut + 58}" width="220" height="112" rx="26" fill="{PERSONNE}"/>')
        self.bloc_texte(cx, haut + 88, nom, "[Personne]", lignes)

    def boite(self, x, y, w, h, nom, techno, lignes, fond=SYSTEME, bord=BORD, couleur=BLANC, epaisseur=1.5, pointille=False):
        tirets = ' stroke-dasharray="6 4"' if pointille else ""
        self.out.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="{fond}" stroke="{bord}" '
            f'stroke-width="{epaisseur}"{tirets}/>'
        )
        hauteur_texte = 40 + 16 * (len(lignes) - 1)
        self.bloc_texte(x + w / 2, y + (h - hauteur_texte) / 2 + 8, nom, techno, lignes, couleur)

    def fenetre(self, x, y, w, h, nom, techno, lignes):
        self.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="{SYSTEME}" stroke="{BORD}" stroke-width="1.5"/>')
        self.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="18" rx="4" fill="{BORD}"/>')
        for i in range(3):
            self.out.append(f'<circle cx="{x + 12 + i * 12}" cy="{y + 9}" r="3.5" fill="#dbe8f6"/>')
        self.bloc_texte(x + w / 2, y + 42, nom, techno, lignes)

    def cylindre(self, x, y, w, h, nom, techno, lignes):
        ry = 14
        self.out.append(
            f'<path d="M{x} {y + ry} A{w / 2} {ry} 0 0 1 {x + w} {y + ry} V{y + h - ry} '
            f'A{w / 2} {ry} 0 0 1 {x} {y + h - ry} Z" fill="{SYSTEME}" stroke="{BORD}" stroke-width="1.5"/>'
        )
        self.out.append(f'<ellipse cx="{x + w / 2}" cy="{y + ry}" rx="{w / 2}" ry="{ry}" fill="none" stroke="{BORD}" stroke-width="1.5"/>')
        self.bloc_texte(x + w / 2, y + 48, nom, techno, lignes)

    def externe(self, x, y, w, h, nom, lignes):
        self.boite(x, y, w, h, nom, "[Système externe]", lignes, fond=EXTERNE, bord=EXTERNE)

    def composant(self, x, y, w, h, nom, techno, lignes, coeur=False):
        self.boite(x, y, w, h, nom, techno, lignes, fond=COMPOSANT, bord=BORD, couleur=FONCE, epaisseur=3 if coeur else 1.5)

    def frontiere(self, x, y, w, h, nom, techno, en_haut=False):
        self.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="none" stroke="{TRAIT}" stroke-width="1.4" stroke-dasharray="8 6"/>')
        base = y + 24 if en_haut else y + h - 24
        self.texte(x + 16, base, nom, 13, True, "#1f1f1f", "start")
        self.texte(x + 16, base + 15, techno, 10.5, couleur="#1f1f1f", ancre="start")

    def legende(self, x, y, elements):
        """elements : liste de (fond, bord, libellé, pointillé)."""
        for fond, bord, libelle, pointille in elements:
            tirets = ' stroke-dasharray="3 2"' if pointille else ""
            self.out.append(f'<rect x="{x}" y="{y}" width="16" height="16" rx="3" fill="{fond}" stroke="{bord}" stroke-width="1.5"{tirets}/>')
            self.texte(x + 24, y + 12.5, libelle, 11.5, couleur="#1f1f1f", ancre="start")
            x += 34 + len(libelle) * 6.6

    # --- classe UML (niveau 4) ------------------------------------------
    def classe(self, x, y, w, nom, stereotype=None, attributs=(), methodes=(), entete=SYSTEME):
        ligne = 17
        h_entete = 46 if stereotype else 30
        h_attr = ligne * len(attributs) + 12 if attributs else 0
        h_meth = ligne * len(methodes) + 12 if methodes else 0
        h = h_entete + h_attr + h_meth
        self.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="{BLANC}" stroke="{BORD}" stroke-width="1.5"/>')
        self.out.append(f'<path d="M{x} {y + h_entete} V{y + 4} Q{x} {y} {x + 4} {y} H{x + w - 4} Q{x + w} {y} {x + w} {y + 4} V{y + h_entete} Z" fill="{entete}"/>')
        couleur_entete = BLANC if entete in (SYSTEME, PERSONNE) else FONCE
        if stereotype:
            self.texte(x + w / 2, y + 17, f"«{stereotype}»", 11, couleur=couleur_entete, italique=True)
            self.texte(x + w / 2, y + 36, nom, 14, True, couleur_entete)
        else:
            self.texte(x + w / 2, y + 20, nom, 14, True, couleur_entete)
        cy = y + h_entete
        if attributs:
            for i, a in enumerate(attributs):
                self.texte(x + 10, cy + 18 + i * ligne, a, 11.5, couleur=FONCE, ancre="start", police=MONO)
            cy += h_attr
            if methodes:
                self.out.append(f'<line x1="{x}" y1="{cy}" x2="{x + w}" y2="{cy}" stroke="{BORD}" stroke-width="1"/>')
        for i, m in enumerate(methodes):
            self.texte(x + 10, cy + 18 + i * ligne, m, 11.5, couleur=FONCE, ancre="start", police=MONO)
        return h

    def enregistrer(self, chemin):
        Path(chemin).write_text("\n".join(self.out + ["</svg>"]), encoding="utf-8")


PERSONNES = [
    ("Locataire", ["Signale un problème, suit", "sa demande, reçoit les e-mails"]),
    ("Gestionnaire", ["Saisit les appels, qualifie,", "planifie les interventions"]),
    ("Responsable de résidence", ["Signale les problèmes", "constatés sur place"]),
    ("Technicien", ["Régie ou prestataire : rédige", "le rapport sur mobile"]),
]


# =========================================================================
# Niveau 1 : contexte
# =========================================================================
def niveau_1(dossier):
    d = Diagramme(
        1220, 760,
        "Illico – diagramme C4 de niveau 1 (contexte)",
        "Quatre types d'utilisateurs utilisent Illico. Illico importe l'export du logiciel de gestion locative, "
        "envoie ses notifications par un service de mail et signale ses erreurs à Sentry.",
    )
    centres = [235, 485, 735, 985]
    for cx in centres:
        d.fleche(cx, 190, 610 + (cx - 610) * 0.35, 300)
    d.etiquette(610, 238, ["Utilisent Illico"], "[HTTPS, navigateur ou mobile]")

    externes = [(310, "Gestion locative", ["Progiciel du bailleur :", "résidences, logements,", "locataires"]),
                (610, "Service de mail", ["Envoie les e-mails", "aux locataires"]),
                (910, "Sentry", ["Suivi des erreurs,", "région UE"])]
    d.fleche(520, 450, 330, 580)
    d.etiquette(395, 505, ["Importe l'export nocturne"], "[CSV]")
    d.fleche(610, 450, 610, 580)
    d.etiquette(610, 520, ["Envoie les notifications"], "[SMTP]")
    d.fleche(700, 450, 890, 580)
    d.etiquette(825, 505, ["Signale les erreurs"], "[HTTPS]")

    for cx, (nom, lignes) in zip(centres, PERSONNES):
        d.personne(cx, 20, nom, lignes)
    d.boite(430, 300, 360, 150, "Illico", "[Système logiciel]",
            ["Suit les demandes d'intervention", "du signalement à la clôture,", "pour un bailleur social"], epaisseur=3)
    for cx, nom, lignes in externes:
        d.externe(cx - 125, 580, 250, 130, nom, lignes)
    d.legende(330, 730, [(PERSONNE, PERSONNE, "Personne", False), (SYSTEME, BORD, "Système étudié", False),
                         (EXTERNE, EXTERNE, "Système externe", False)])
    d.enregistrer(dossier / "c4-niveau-1-contexte.svg")


# =========================================================================
# Niveau 2 : conteneurs
# =========================================================================
def niveau_2(dossier):
    d = Diagramme(
        1220, 930,
        "Illico – diagramme C4 de niveau 2 (conteneurs)",
        "Les utilisateurs passent par l'application monopage, livrée par le serveur web. L'application appelle l'API, "
        "qui lit et écrit dans PostgreSQL, stocke les fichiers dans SeaweedFS, envoie les notifications par le service "
        "de mail, importe l'export du logiciel de gestion locative et signale ses erreurs à Sentry.",
    )
    d.frontiere(40, 270, 880, 600, "Illico", "[Système logiciel]")
    for cx in (150, 390, 630, 870):
        d.fleche(cx, 190, 460 + (cx - 150) * 0.27, 330)
    d.etiquette(560, 235, ["Utilisent l'application"], "[HTTPS, navigateur ou mobile]")
    d.fleche(310, 395, 420, 395)
    d.etiquette(365, 382, ["Livre", "l'application"], "[HTTPS]")
    d.fleche(560, 460, 560, 560)
    d.etiquette(560, 500, ["Appelle l'API"], "[JSON/HTTPS, session]")
    d.fleche(420, 625, 310, 625)
    d.etiquette(365, 612, ["Lit et", "écrit"], "[JDBC]")
    d.fleche(560, 690, 560, 740)
    d.etiquette(640, 712, ["Stocke les photos"], "[API S3]")
    d.fleche(700, 380, 1010, 380)
    d.etiquette(855, 367, ["Signale les erreurs"], "[HTTPS]")
    d.fleche(700, 590, 1010, 430)
    d.etiquette(855, 500, ["Signale les erreurs"], "[HTTPS]")
    d.fleche(700, 630, 1010, 585)
    d.etiquette(855, 598, ["Envoie les notifications"], "[SMTP]")
    d.fleche(700, 665, 1010, 765)
    d.etiquette(855, 706, ["Importe l'export nocturne"], "[CSV]")

    for cx, (nom, lignes) in zip((150, 390, 630, 870), PERSONNES):
        d.personne(cx, 20, nom, lignes)
    d.boite(70, 330, 240, 130, "Serveur web", "[Conteneur : Nginx]",
            ["Livre l'application et relaie", "/api vers l'API (même", "origine pour les cookies)"])
    d.fenetre(420, 330, 280, 130, "Application monopage", "[Conteneur : Angular 22, PWA]",
              ["Toutes les fonctions d'Illico,", "dans le navigateur ou installée", "sur mobile"])
    d.boite(420, 560, 280, 130, "API", "[Conteneur : Java 25, Spring Boot 4]",
            ["Règles métier, sécurité", "(session, double facteur),", "import du patrimoine"])
    d.cylindre(70, 560, 240, 130, "Base de données", "[Conteneur : PostgreSQL 17]",
               ["Demandes, patrimoine, comptes,", "journal de sécurité"])
    d.cylindre(440, 740, 240, 110, "Stockage de fichiers", "[Conteneur : SeaweedFS]",
               ["Photos et rapports", "d'intervention"])
    d.externe(1010, 330, 190, 120, "Sentry", ["Suivi des erreurs,", "région UE"])
    d.externe(1010, 520, 190, 120, "Service de mail", ["Envoie les e-mails", "aux locataires"])
    d.externe(1010, 710, 190, 130, "Gestion locative", ["Progiciel du bailleur :", "résidences, logements,", "locataires"])
    d.legende(40, 895, [(PERSONNE, PERSONNE, "Personne", False), (SYSTEME, BORD, "Conteneur", False),
                        (EXTERNE, EXTERNE, "Système externe", False), (BLANC, TRAIT, "Frontière du système", True)])
    d.enregistrer(dossier / "c4-niveau-2-conteneurs.svg")


# =========================================================================
# Niveau 3 : composants de l'API
# =========================================================================
def niveau_3(dossier):
    d = Diagramme(
        1310, 1150,
        "Illico – diagramme C4 de niveau 3 (composants de l'API)",
        "Les requêtes de l'application monopage traversent la chaîne de filtres de sécurité, puis les contrôleurs. "
        "Les services d'application modifient l'agrégat Demande et l'enregistrent. Le domaine publie des événements. "
        "En pointillés, les composants prévus et pas encore codés : l'écouteur de notifications et l'adaptateur de "
        "mail (US-15), l'import nocturne du patrimoine au travers d'une couche anticorruption et ses dépôts (US-06).",
    )
    C = {1: 190, 2: 500, 3: 810, 4: 1120}  # centres des colonnes
    LW, LH = 250, 112
    R = {2: 410, 3: 580, 4: 750}  # haut des rangées

    def pos(col, rang):
        return C[col] - LW / 2, R[rang], LW, LH

    d.frontiere(40, 200, 1230, 730, "API", "[Conteneur : Java 25, Spring Boot 4]", en_haut=True)

    # Relations
    d.fleche(345, 140, 345, 250)
    d.etiquette(345, 168, ["Appelle l'API"], "[JSON/HTTPS, session]")
    d.fleche(270, 350, 205, 410)
    d.fleche(420, 350, 485, 410)
    d.etiquette(345, 382, ["Transmet les requêtes autorisées"])
    d.fleche(C[1], 522, C[1], 580)
    d.etiquette(C[1], 555, ["Utilise"])
    d.fleche(C[2], 522, C[2], 580)
    d.etiquette(C[2], 555, ["Utilise"])
    d.fleche(C[1], 692, C[1], 750)
    d.etiquette(C[1], 725, ["Utilise"])
    d.fleche(C[2], 692, C[2], 750)
    d.etiquette(C[2], 725, ["Charge, enregistre"])
    d.fleche(625, 636, 685, 636)
    d.etiquette(655, 618, ["Modifie"])
    d.fleche(C[3], 692, C[3], 750)
    d.etiquette(C[3], 718, ["Publie StatutDemandeChange"], "[événement Spring]")
    d.fleche(935, 806, 995, 806)
    d.etiquette(965, 788, ["Utilise"])
    d.fleche(C[4], 522, C[4], 580)
    d.etiquette(C[4], 555, ["Enregistre"])
    d.fleche(C[4], 410, C[4], 160)
    d.etiquette(C[4], 300, ["Lit l'export nocturne"], "[CSV]")
    # Accès à la base : sous les rangées
    d.fleche(C[1] + 30, 862, C[1] + 30, 990)
    d.fleche(C[2] - 50, 862, C[2] - 50, 990)
    d.chemin([(1245, 636), (1258, 636), (1258, 885), (520, 885), (520, 990)])
    d.etiquette(330, 960, ["Lit et écrit"], "[JPA/JDBC]")
    d.fleche(C[4], 862, C[4], 990)
    d.etiquette(C[4], 960, ["Envoie les e-mails"], "[SMTP]")

    # Éléments extérieurs à l'API
    d.fenetre(220, 30, 250, 110, "Application monopage", "[Conteneur : Angular 22]", ["Interface des utilisateurs"])
    d.externe(995, 30, 250, 130, "Gestion locative", ["Progiciel du bailleur :", "résidences, logements,", "locataires"])
    d.cylindre(150, 990, 390, 120, "Base de données", "[Conteneur : PostgreSQL 17]", ["Demandes, patrimoine, comptes,", "journal de sécurité"])
    d.externe(995, 990, 250, 120, "Service de mail", ["SMTP (Mailpit en", "développement)"])

    # Composants
    d.composant(195, 250, 300, 100, "Chaîne de filtres de sécurité", "[Composant : Spring Security]",
                ["Session, CSRF, contrôle d'accès"])
    def prevu(col, rang, nom, techno, lignes):
        """Composant conçu mais pas encore codé : contour en pointillés."""
        d.boite(*pos(col, rang), nom, techno, lignes, fond=BLANC, bord=BORD, couleur=FONCE, pointille=True)

    d.composant(*pos(1, 2), "AuthentificationController", "[Composant : Spring MVC]", ["/api/auth : connexion,", "second facteur, déconnexion"])
    d.composant(*pos(2, 2), "Contrôleurs des demandes", "[Composant : Spring MVC]", ["DemandeController : saisir, consulter", "SuiviDemandeController : qualifier,", "planifier, clôturer"])
    d.composant(*pos(4, 2), "Import du patrimoine", "[Composant : @Scheduled, ImportController]", ["Couche anticorruption : lit,", "valide, traduit le CSV"])
    d.composant(*pos(1, 3), "ConnexionService", "[Composant : Spring, @Transactional]", ["Mot de passe Argon2id, TOTP,", "verrouillage, JournalSecurite"])
    d.composant(*pos(2, 3), "Services d'application", "[Composant : Spring, @Transactional]", ["Saisie, Consultation, Suivi,", "EnregistrementDemande"])
    d.composant(*pos(3, 3), "Domaine Demandes", "[Composant : Java, entités JPA]", ["Agrégat Demande, State,", "Strategy, événements"], coeur=True)
    d.composant(*pos(4, 3), "Dépôts du patrimoine", "[Composant : Spring Data JPA]", ["Résidences, logements,", "locataires, rapports"])
    d.composant(*pos(1, 4), "Dépôts de la sécurité", "[Composant : Spring Data JPA]", ["UtilisateurRepository,", "EvenementSecuriteRepository"])
    d.composant(*pos(2, 4), "DemandeRepository", "[Composant : Spring Data JPA]", ["Un repository par agrégat"])
    prevu(3, 4, "Écouteur de notifications", "[Prévu, US-15 : @EventListener]", ["Choisit le message selon", "le nouveau statut"])
    prevu(4, 4, "NotificateurMail", "[Prévu, US-15 : Spring Mail]", ["Adaptateur de l'interface", "Notificateur"])

    d.legende(40, 1125, [(COMPOSANT, BORD, "Composant", False), (BLANC, BORD, "Composant prévu", True),
                         (SYSTEME, BORD, "Conteneur", False), (EXTERNE, EXTERNE, "Système externe", False),
                         (BLANC, TRAIT, "Frontière du conteneur", True)])
    d.enregistrer(dossier / "c4-niveau-3-composants-api.svg")


# =========================================================================
# Niveau 4 : code de l'agrégat Demande
# =========================================================================
def niveau_4(dossier):
    d = Diagramme(
        1380, 1000,
        "Illico – diagramme C4 de niveau 4 (code de l'agrégat Demande)",
        "Diagramme de classes UML de l'agrégat Demande : la racine Demande est créée à partir d'un signalement, "
        "contient ses interventions, délègue son cycle de vie aux états de StatutDemande (pattern State), "
        "calcule son échéance avec une règle par urgence (pattern Strategy) et publie l'événement "
        "StatutDemandeChange (pattern Observer).",
    )
    # Relations
    d.chemin([(250, 467), (250, 560)], pointille=False, fin=None, debut="losange")
    d.texte(262, 548, "0..*  interventions, ordonnées", 11.5, couleur=TEXTE_TRAIT, ancre="start")
    d.chemin([(460, 110), (530, 110)], pointille=False)
    d.texte(495, 100, "statut", 11.5, couleur=TEXTE_TRAIT)
    for x in (585, 700, 815):
        d.chemin([(x, 300), (x, 234)], pointille=True, fin="triangle")
        d.chemin([(x, 392), (x, 330)], pointille=True, fin=None)
    d.chemin([(300, 40), (300, 20), (920, 20), (920, 110), (940, 110)])
    d.texte(1010, 16, "«utilise» pour calculer l'échéance", 11.5, couleur=TEXTE_TRAIT)
    d.chemin([(1150, 161), (1150, 280)], pointille=False)
    d.texte(1162, 225, "1 par urgence", 11.5, couleur=TEXTE_TRAIT, ancre="start")
    for x in (1030, 1150, 1270):
        d.chemin([(x, 470), (x, 372)], pointille=True, fin="triangle")
    d.chemin([(460, 445), (500, 445), (500, 573), (530, 573)])
    d.texte(505, 438, "«publie»", 11.5, couleur=TEXTE_TRAIT, ancre="start")
    d.chemin([(40, 440), (22, 440), (22, 903), (40, 903)])
    d.texte(30, 830, "«créée à partir de»", 11.5, couleur=TEXTE_TRAIT, ancre="start")

    # Classes
    d.classe(40, 40, 420, "Demande", "racine d'agrégat, entité JPA",
             ["- numero : NumeroDemande", "- localisation : Localisation", "- description : String",
              "- canal : Canal", "- saisieLe : Instant", "- categorie : Categorie", "- urgence : Urgence",
              "- echeance : Echeance", "- statut : StatutDemande", "- interventions : List<Intervention>",
              "- evenements : List<StatutDemandeChange>"],
             ["+ saisirEnLigne(numero, signalement, calcul, t) {static}",
              "+ saisirPourLeCompte(…, canal, …) {static}",
              "+ qualifier(categorie, urgence, calcul, t)", "+ ajouterIntervention(corps, t)",
              "+ planifier(creneau, intervenant, t)", "+ demarrerIntervention(t)", "+ terminerIntervention(t)",
              "+ signalerAbsence(t)", "+ cloturer(t)", "+ actionsPossibles() : Set<ActionDemande>",
              "+ retirerEvenements() : List<…>"])
    d.classe(40, 560, 420, "Intervention", "entité JPA, interne à l'agrégat",
             ["- ordre : int", "- corpsDeMetier : CorpsDeMetier", "- statut : StatutIntervention",
              "- creneau : Creneau", "- intervenant : IntervenantId"],
             ["~ planifier(creneau, intervenant)", "~ demarrer()", "~ terminer()", "~ signalerAbsence()"])
    d.classe(40, 840, 420, "Signalement", "value object, record",
             ["localisation : Localisation", "description : String", "categorie : Categorie",
              "urgence : Urgence"], entete=COMPOSANT)

    d.classe(530, 40, 340, "StatutDemande", "interface scellée, pattern State",
             [], ["+ libelle() : String", "+ qualifier() : StatutDemande", "+ ajouterIntervention() : …",
                  "+ planifier() : StatutDemande", "+ demarrer() : StatutDemande",
                  "+ terminerIntervention(derniere) : …", "+ signalerAbsence() : StatutDemande",
                  "+ cloturer() : StatutDemande"])
    for i, nom in enumerate(["Nouvelle", "Qualifiee", "Planifiee"]):
        d.classe(530 + i * 115, 300, 110, nom, entete=COMPOSANT)
    for i, nom in enumerate(["EnCours", "Terminee", "Close"]):
        d.classe(530 + i * 115, 392, 110, nom, entete=COMPOSANT)
    d.texte(700, 452, "Une transition interdite lève", 11.5, couleur=TEXTE_TRAIT)
    d.texte(700, 468, "TransitionInterditeException", 11.5, couleur=TEXTE_TRAIT, police=MONO)

    d.classe(530, 510, 340, "StatutDemandeChange", "événement du domaine, record",
             ["numero : NumeroDemande", "ancien : StatutDemande", "nouveau : StatutDemande", "survenuLe : Instant"],
             entete=COMPOSANT)

    d.classe(940, 40, 400, "CalculEcheance", "service du domaine",
             ["- regles : Map<Urgence, RegleEcheance>"],
             ["+ parDefaut() : CalculEcheance {static}", "+ calculer(urgence, depuis) : Echeance"])
    d.classe(980, 280, 340, "RegleEcheance", "interface, pattern Strategy",
             [], ["+ urgence() : Urgence", "+ echeance(depuis : Instant) : Echeance"])
    for x, nom, delai in ((975, "RegleImmediate", "24 heures"), (1095, "RegleUrgente", "72 heures"),
                          (1215, "RegleNormale", "15 jours ouvrés")):
        d.classe(x - 5, 470, 120, nom, entete=COMPOSANT)
        d.texte(x + 55, 520, delai, 11.5, couleur=TEXTE_TRAIT)

    # Légende des notations UML
    x, y = 560, 700
    d.texte(x, y, "Notation UML", 13, True, "#1f1f1f", "start")
    d.chemin([(x, y + 24), (x + 60, y + 24)], pointille=False, fin=None, debut="losange")
    d.texte(x + 72, y + 28, "Composition : la partie n'existe pas sans le tout", 11.5, couleur="#1f1f1f", ancre="start")
    d.chemin([(x, y + 50), (x + 60, y + 50)], pointille=True, fin="triangle")
    d.texte(x + 72, y + 54, "Réalisation : implémente l'interface", 11.5, couleur="#1f1f1f", ancre="start")
    d.chemin([(x, y + 76), (x + 60, y + 76)], pointille=True)
    d.texte(x + 72, y + 80, "Dépendance : utilise ou crée", 11.5, couleur="#1f1f1f", ancre="start")
    d.chemin([(x, y + 102), (x + 60, y + 102)], pointille=False)
    d.texte(x + 72, y + 106, "Association : référence l'objet", 11.5, couleur="#1f1f1f", ancre="start")
    d.texte(x, y + 140, "- privé   + public   ~ package", 11.5, couleur="#1f1f1f", ancre="start", police=MONO)
    d.texte(x, y + 164, "En-tête bleu foncé : entité, service, interface", 11.5, couleur="#1f1f1f", ancre="start")
    d.texte(x, y + 188, "En-tête bleu clair : value object, état, règle, événement", 11.5, couleur="#1f1f1f", ancre="start")
    d.texte(x, y + 212, "t : instant fourni par l'appelant (le domaine ne lit pas l'horloge)", 11.5, couleur="#1f1f1f", ancre="start")
    d.enregistrer(dossier / "c4-niveau-4-agregat-demande.svg")


# =========================================================================
# Modélisation DDD : context map
# =========================================================================
TRADUCTION = "#e4e4e4"


def context_map(dossier):
    d = Diagramme(
        1090, 780,
        "Illico – context map",
        "Six bounded contexts. Le progiciel de gestion locative alimente le Patrimoine au travers d'une couche "
        "anticorruption. Le Patrimoine fournit logements et locataires, et les Prestataires fournissent les "
        "intervenants, au contexte Traitement des demandes, coeur du domaine (Customer / Supplier). Les Prestataires "
        "fournissent aussi à Identité et accès l'entreprise de chaque technicien. Identité et accès fournit "
        "l'utilisateur et son rôle. Traitement des demandes publie des événements écoutés par Preuve d'intervention "
        "et par Notifications, qui envoie les e-mails par un adaptateur.",
    )
    d.texte(40, 40, "Le contexte Traitement des demandes est au centre et se protège de l'import externe", 17, True,
            "#1f1f1f", "start")
    # relations
    d.fleche(530, 140, 580, 140)
    d.fleche(780, 140, 830, 140)
    d.fleche(900, 190, 740, 320)
    d.etiquette(895, 258, ["logement, locataire"], "Customer / Supplier")
    d.fleche(230, 190, 400, 320)
    d.etiquette(300, 238, ["intervenant"], "Customer / Supplier")
    d.fleche(110, 190, 110, 330)
    d.etiquette(110, 252, ["entreprise", "du technicien"], "Customer / Supplier")
    d.fleche(260, 400, 400, 400)
    d.etiquette(330, 382, ["utilisateur, rôle"], "Customer / Supplier")
    d.fleche(740, 420, 830, 420)
    d.etiquette(785, 470, ["intervention", "terminée"], "Événements")
    d.fleche(570, 460, 570, 570)
    d.etiquette(650, 508, ["changement", "de statut"], "Événements · Observer")
    d.fleche(670, 620, 780, 620)
    d.etiquette(725, 602, ["Adapter"], "[SMTP]")

    d.composant(40, 90, 220, 100, "Prestataires", "[Supporting · prestataires]", ["Entreprises, contrats,", "techniciens"])
    d.externe(330, 90, 200, 100, "Gestion locative", ["Progiciel du bailleur", "(legacy)"])
    d.boite(580, 90, 200, 100, "Anticorruption Layer", "[Couche de traduction]", ["Lit, valide, traduit", "l'export CSV"],
            fond=TRADUCTION, bord=TRAIT, couleur=FONCE)
    d.composant(830, 90, 220, 100, "Patrimoine", "[Supporting · patrimoine]", ["Résidences, logements,", "locataires"])
    d.composant(40, 330, 220, 110, "Identité et accès", "[Generic · securite]", ["Comptes, connexion forte,", "rôles, journal"])
    d.boite(400, 300, 340, 160, "Traitement des demandes", "[Core domain · demandes]",
            ["Saisie multicanal, qualification,", "interventions en chaîne, délais,", "rappels, clôture"], epaisseur=3)
    d.composant(830, 360, 220, 110, "Preuve d'intervention", "[Supporting · preuves]",
                ["Compte rendu, signature,", "rapport PDF immuable"])
    d.composant(470, 570, 200, 100, "Notifications", "[Supporting · notifications]", ["Informe le locataire"])
    d.externe(780, 570, 200, 100, "Service de mail", ["SMTP"])
    d.legende(40, 740, [(SYSTEME, BORD, "Domaine cœur", False), (COMPOSANT, BORD, "Bounded context", False),
                        (TRADUCTION, TRAIT, "Couche de traduction", False), (EXTERNE, EXTERNE, "Système externe", False)])
    d.enregistrer(dossier / "ddd-context-map.svg")


# =========================================================================
# Modélisation DDD : context distillation
# =========================================================================
def distillation(dossier):
    """Les sous-domaines placés selon la différenciation métier et la complexité du modèle, comme dans le cours."""
    W, H = 1000, 720
    d = Diagramme(
        W, H,
        "Illico – context distillation",
        "Les six sous-domaines d'Illico placés selon deux axes : la différenciation métier en abscisse, la "
        "complexité du modèle en ordonnée. Traitement des demandes est le core domain, en haut à droite : budget "
        "élevé. Identité et accès est un generic subdomain, dans la bande de gauche : complexe mais sans valeur "
        "différenciante, couvert par des briques existantes. Patrimoine, Prestataires, Notifications et Preuve "
        "d'intervention sont des supporting subdomains : budget modéré.",
    )
    d.texte(40, 40, "Context distillation : où mettre l'effort", 17, True, "#1f1f1f", "start")
    x0, y0, x1, y1 = 120, 80, 940, 600   # zone du graphique (y croît vers le bas)
    xm, ym = (x0 + x1) / 2, (y0 + y1) / 2
    # Même forme que le schéma du cours : generic en bande verticale à gauche (faible différenciation,
    # quelle que soit la complexité), supporting en « L », core en haut à droite.
    xg = x0 + (x1 - x0) * 0.25          # fin de la bande generic
    xc, yc = x0 + (x1 - x0) * 0.5, y0 + (y1 - y0) * 0.75   # coin bas gauche du core
    d.out.append(f'<rect x="{xg}" y="{y0}" width="{x1 - xg}" height="{y1 - y0}" fill="#ebfbee" stroke="#ced4da"/>')
    d.out.append(f'<rect x="{x0}" y="{y0}" width="{xg - x0}" height="{y1 - y0}" fill="#f1f3f5" stroke="#ced4da"/>')
    d.out.append(f'<rect x="{xc}" y="{y0}" width="{x1 - xc}" height="{yc - y0}" fill="#dbe4ff" stroke="#ced4da"/>')
    d.texte(x0 + 12, y0 + 24, "GENERIC", 13, True, "#495057", "start")
    for i, ligne in enumerate(["Budget faible", "Partenaires externes,", "briques existantes"]):
        d.texte(x0 + 12, y0 + 42 + i * 15, ligne, 11, couleur="#495057", ancre="start")
    d.texte(xc + 14, y0 + 24, "CORE", 13, True, "#495057", "start")
    for i, ligne in enumerate(["Budget élevé", "Métier expérimenté, développeur senior"]):
        d.texte(xc + 14, y0 + 42 + i * 15, ligne, 11, couleur="#495057", ancre="start")
    d.texte(xg + 14, y1 - 38, "SUPPORTING", 13, True, "#495057", "start")
    d.texte(xg + 14, y1 - 20, "Budget modéré · métier et développeur intermédiaires ou juniors", 11,
            couleur="#495057", ancre="start")
    # axes
    d.out.append(f'<line x1="{x0}" y1="{y1}" x2="{x1 + 20}" y2="{y1}" stroke="{FONCE}" stroke-width="1.4" marker-end="url(#fleche)"/>')
    d.out.append(f'<line x1="{x0}" y1="{y1}" x2="{x0}" y2="{y0 - 20}" stroke="{FONCE}" stroke-width="1.4" marker-end="url(#fleche)"/>')
    d.texte(xm, y1 + 40, "Différenciation métier", 12.5, True, FONCE)
    d.texte(x0, y1 + 22, "faible", 11, couleur=TEXTE_TRAIT, ancre="start")
    d.texte(x1, y1 + 22, "forte", 11, couleur=TEXTE_TRAIT, ancre="end")
    d.out.append(f'<text x="{x0 - 50}" y="{ym}" font-size="12.5" font-weight="bold" fill="{FONCE}" text-anchor="middle" '
                 f'transform="rotate(-90 {x0 - 50} {ym})">Complexité du modèle</text>')
    d.texte(x0 - 10, y1 - 4, "faible", 11, couleur=TEXTE_TRAIT, ancre="end")
    d.texte(x0 - 10, y0 + 12, "forte", 11, couleur=TEXTE_TRAIT, ancre="end")

    def point(x, y, nom, detail):
        d.out.append(f'<circle cx="{x}" cy="{y}" r="9" fill="{PERSONNE}" stroke="{BLANC}" stroke-width="2"/>')
        d.texte(x + 16, y + 1, nom, 13, True, FONCE, "start")
        for i, ligne in enumerate(detail):
            d.texte(x + 16, y + 18 + i * 15, ligne, 11, couleur="#343a40", ancre="start")

    point(640, 170, "Traitement des demandes", ["Saisie multicanal, qualification,", "interventions en chaîne, délais"])
    point(132, 250, "Identité et accès", ["Connexion forte, rôles,", "cloisonnement, journal", "d'audit"])
    point(338, 300, "Patrimoine", ["Logements, locataires,", "importés chaque nuit"])
    point(338, 390, "Prestataires", ["Entreprises, contrats,", "techniciens"])
    point(338, 480, "Notifications", ["Avis de passage,", "changements de statut"])
    point(560, 505, "Preuve d'intervention", ["Compte rendu, signature,", "rapport PDF immuable"])
    d.enregistrer(dossier / "ddd-context-distillation.svg")

# =========================================================================
# Modélisation DDD : agrégat Demande
# =========================================================================
def agregat(dossier):
    d = Diagramme(
        1000, 610,
        "Illico – agrégat Demande",
        "La racine Demande contient ses interventions ordonnées. Les value objects sont à l'intérieur de "
        "l'agrégat. Le logement (contexte Patrimoine), les intervenants (contexte Prestataires) et les rappels sont "
        "hors de l'agrégat et référencés par identifiant ; le rapport d'intervention (contexte Preuve "
        "d'intervention) référence l'intervention par son identifiant.",
    )

    def pastilles(x, y, noms, largeur_max):
        cx, cy = x, y
        for nom in noms:
            w = len(nom) * 7 + 20
            if cx + w > x + largeur_max:
                cx, cy = x, cy + 32
            d.out.append(f'<rect x="{cx}" y="{cy}" width="{w}" height="24" rx="12" fill="{BLANC}" stroke="{BORD}" stroke-width="1"/>')
            d.texte(cx + w / 2, cy + 16, nom, 11.5, couleur=FONCE)
            cx += w + 8

    def entite(x, y, w, h, nom, ligne, vos, fond, couleur):
        d.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="{fond}" stroke="{BORD}" stroke-width="{3 if fond == SYSTEME else 1.5}"/>')
        d.texte(x + w / 2, y + 26, nom, 15, True, couleur)
        d.texte(x + w / 2, y + 46, ligne, 11.5, couleur=couleur)
        if vos:
            pastilles(x + 20, y + 62, vos, w - 40)

    d.out.append(f'<rect x="30" y="70" width="600" height="460" rx="10" fill="#f4f6f8" stroke="{TRAIT}" stroke-width="1.4" stroke-dasharray="8 6"/>')
    d.texte(46, 94, "Frontière de l'agrégat", 13, True, "#1f1f1f", "start")
    d.texte(30, 40, "Toute modification passe par la racine Demande", 17, True, "#1f1f1f", "start")

    d.chemin([(330, 270), (330, 330)], pointille=False, fin=None, debut="losange")
    d.texte(342, 312, "0..*, ordonnées", 11.5, couleur=TEXTE_TRAIT, ancre="start")
    for y in (145, 385):
        d.fleche(630, y, 700, y)
    for y in (260, 495):
        d.fleche(700, y, 630, y)

    entite(60, 110, 540, 160, "Demande (racine, entité)", "qualifier, ajouterIntervention, planifier, clôturer",
           ["NumeroDemande", "Localisation", "Canal", "Categorie", "Urgence", "Echeance", "StatutDemande"], SYSTEME, BLANC)
    entite(60, 330, 540, 170, "Intervention (entité interne)", "planifier, démarrer, terminer, signalerAbsence",
           ["CorpsDeMetier", "Ordre", "Creneau", "StatutIntervention", "IntervenantId"], COMPOSANT, FONCE)
    d.composant(700, 100, 260, 90, "Logement", "[Contexte Patrimoine]", ["Référencé par identifiant"])
    d.composant(700, 215, 260, 90, "Rappel", "[Autre agrégat]", ["Vise la demande"])
    d.composant(700, 340, 260, 90, "Intervenant", "[Contexte Prestataires]", ["Régie ou prestataire"])
    d.composant(700, 450, 260, 90, "Rapport d'intervention", "[Contexte Preuve d'intervention]",
                ["Vise l'intervention"])
    d.out.append(f'<rect x="660" y="572" width="16" height="16" rx="8" fill="{BLANC}" stroke="{BORD}"/>')
    d.texte(684, 585, "Value object", 11.5, couleur="#1f1f1f", ancre="start")
    d.chemin([(780, 580), (820, 580)])
    d.texte(828, 585, "Référence par identifiant", 11.5, couleur="#1f1f1f", ancre="start")
    d.enregistrer(dossier / "ddd-agregat-demande.svg")


# =========================================================================
# Diagramme de séquence : connexion en deux étapes
# =========================================================================
def sequence_connexion(dossier):
    acteurs = [  # (clé, x, nom, technologie, fond)
        ("u", 110, "Utilisatrice", "[Personne]", PERSONNE),
        ("spa", 320, "Application monopage", "[Angular]", SYSTEME),
        ("f", 535, "Filtres de sécurité", "[Spring Security]", COMPOSANT),
        ("c", 750, "AuthentificationController", "[Spring MVC]", COMPOSANT),
        ("s", 965, "ConnexionService", "[Spring, @Transactional]", COMPOSANT),
        ("b", 1180, "Base de données", "[PostgreSQL]", SYSTEME),
    ]
    X = {cle: x for cle, x, *_ in acteurs}
    etapes = [
        ("phase", "1. Au chargement de l'application"),
        ("msg", "spa", "c", ["GET /api/auth/csrf"]),
        ("ret", "c", "spa", ["200 · Set-Cookie : XSRF-TOKEN (lisible par le script)"]),
        ("phase", "2. Identifiant et mot de passe"),
        ("msg", "u", "spa", ["identifiant, mot de passe"]),
        ("msg", "spa", "f", ["POST /api/auth/connexion", "en-tête X-XSRF-TOKEN"]),
        ("note", "f", ["Compare l'en-tête au cookie XSRF-TOKEN :", "403 s'ils diffèrent (protection CSRF)"]),
        ("msg", "f", "c", ["connexion(demande)"]),
        ("msg", "c", "s", ["verifierMotDePasse(identifiant, …, ip)"]),
        ("msg", "s", "b", ["findByIdentifiant(IdentifiantNormalise)"]),
        ("ret", "b", "s", ["compte, ou rien"]),
        ("note", "s", ["Argon2id, toujours calculé (empreinte factice si le compte",
                       "est inconnu) · échec : journal, compteur, verrou à 5"]),
        ("ret", "s", "c", ["identifiant du compte, ou vide"]),
        ("note", "c", ["changeSessionId() · en session :", "EtapeMotDePasseValidee, valable 5 min"]),
        ("ret", "c", "spa", ["200 SECOND_FACTEUR_REQUIS · Set-Cookie : JSESSIONID",
                             "(HttpOnly, Secure, SameSite=Strict)"]),
        ("note", "spa", ["Refus : 401 et message générique,", "sans dire ce qui était faux"]),
        ("phase", "3. Code de l'application d'authentification"),
        ("msg", "u", "spa", ["code à 6 chiffres"]),
        ("msg", "spa", "f", ["POST /api/auth/second-facteur", "X-XSRF-TOKEN + cookie de session"]),
        ("msg", "f", "c", ["secondFacteur(demande)"]),
        ("msg", "c", "s", ["verifierSecondFacteur(étape, code, ip)"]),
        ("msg", "s", "b", ["findById(utilisateurId)"]),
        ("ret", "b", "s", ["compte"]),
        ("note", "s", ["TOTP RFC 6238, tolérance ± 30 s ·", "un code déjà utilisé est refusé"]),
        ("msg", "s", "b", ["dernier pas TOTP, connexion, journal"]),
        ("ret", "s", "c", ["UtilisateurConnecte"]),
        ("note", "c", ["changeSessionId() · contexte de", "sécurité enregistré en session"]),
        ("ret", "c", "spa", ["200 CONNECTE"]),
        ("phase", "4. Chargement du profil"),
        ("msg", "spa", "c", ["GET /api/auth/moi"]),
        ("ret", "c", "spa", ["{ identifiant, rôle }"]),
        ("note", "spa", ["profil mémorisé (signal),", "navigation vers /espace"]),
        ("ret", "spa", "u", ["« Mon espace »"]),
    ]

    # Hauteur
    y = 150
    lignes = []
    for e in etapes:
        if e[0] == "phase":
            h = 40
        elif e[0] == "note":
            h = 16 * len(e[2]) + 24
        else:
            h = 16 * len(e[3]) + 26
        lignes.append((e, y, h))
        y += h
    hauteur = y + 70

    d = Diagramme(
        1300, hauteur,
        "Illico – séquence de la connexion en deux étapes",
        "Au démarrage, l'application récupère un cookie XSRF-TOKEN. La première étape envoie identifiant et "
        "mot de passe ; l'API vérifie le jeton CSRF, puis le mot de passe avec Argon2id, change l'identifiant "
        "de session et mémorise l'étape pendant cinq minutes. La seconde étape vérifie le code TOTP, refuse "
        "un code déjà utilisé, change à nouveau l'identifiant de session et ouvre la session. L'application "
        "charge enfin le profil et affiche l'espace connecté.",
    )
    d.texte(40, 30, "Connexion en deux étapes", 17, True, "#1f1f1f", "start")
    d.texte(40, 50, "Entre l'application et l'API, le serveur web relaie /api : une seule origine, condition des "
            "cookies SameSite=Strict (ADR-0003).", 11.5, couleur=TEXTE_TRAIT, ancre="start")

    # Lignes de vie
    for cle, x, nom, techno, fond in acteurs:
        d.out.append(f'<line x1="{x}" y1="130" x2="{x}" y2="{hauteur - 30}" stroke="{TRAIT}" stroke-width="1" stroke-dasharray="4 4"/>')
    for cle, x, nom, techno, fond in acteurs:
        couleur = FONCE if fond == COMPOSANT else BLANC
        d.out.append(f'<rect x="{x - 98}" y="70" width="196" height="60" rx="6" fill="{fond}" stroke="{BORD}" stroke-width="1.2"/>')
        d.texte(x, 95, nom, 12.5, True, couleur)
        d.texte(x, 113, techno, 10, couleur=couleur)

    for e, y, h in lignes:
        if e[0] == "phase":
            d.out.append(f'<rect x="20" y="{y + 6}" width="1260" height="26" fill="#eef3f8"/>')
            d.texte(30, y + 24, e[1], 12.5, True, "#1f1f1f", "start")
        elif e[0] == "note":
            x = X[e[1]]
            largeur = max(len(l) for l in e[2]) * 6.5 + 20
            gauche = min(max(x - largeur / 2, 20), 1280 - largeur)
            d.out.append(f'<rect x="{gauche}" y="{y + 6}" width="{largeur}" height="{h - 12}" rx="4" fill="#fff8db" stroke="#b49b3c"/>')
            for i, l in enumerate(e[2]):
                d.texte(gauche + largeur / 2, y + 24 + i * 16, l, 11, couleur="#3d3416")
        else:
            x1, x2 = X[e[1]], X[e[2]]
            ya = y + h - 8
            if e[0] == "msg":
                d.out.append(f'<line x1="{x1}" y1="{ya}" x2="{x2}" y2="{ya}" stroke="#404040" stroke-width="1.4" marker-end="url(#pleine)"/>')
            else:
                d.out.append(f'<line x1="{x1}" y1="{ya}" x2="{x2}" y2="{ya}" stroke="{TRAIT}" stroke-width="1.3" stroke-dasharray="6 4" marker-end="url(#fleche)"/>')
            cx = (x1 + x2) / 2
            for i, l in enumerate(e[3]):
                yl = ya - 8 - (len(e[3]) - 1 - i) * 16
                largeur = len(l) * 6.3 + 10
                d.out.append(f'<rect x="{cx - largeur / 2}" y="{yl - 12}" width="{largeur}" height="16" fill="{BLANC}"/>')
                d.texte(cx, yl, l, 11, i == 0 and e[0] == "msg", "#1f1f1f")

    d.out.insert(4, f'<defs><marker id="pleine" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0 0L10 5L0 10z" fill="#404040"/></marker></defs>')
    yl = hauteur - 22
    d.chemin([(40, yl), (90, yl)], pointille=False, fin=None)
    d.out.append(f'<line x1="40" y1="{yl}" x2="90" y2="{yl}" stroke="#404040" stroke-width="1.4" marker-end="url(#pleine)"/>')
    d.texte(100, yl + 4, "Appel", 11.5, couleur="#1f1f1f", ancre="start")
    d.out.append(f'<line x1="170" y1="{yl}" x2="220" y2="{yl}" stroke="{TRAIT}" stroke-width="1.3" stroke-dasharray="6 4" marker-end="url(#fleche)"/>')
    d.texte(230, yl + 4, "Réponse", 11.5, couleur="#1f1f1f", ancre="start")
    d.out.append(f'<rect x="310" y="{yl - 9}" width="18" height="16" rx="3" fill="#fff8db" stroke="#b49b3c"/>')
    d.texte(336, yl + 4, "Traitement interne", 11.5, couleur="#1f1f1f", ancre="start")
    d.enregistrer(dossier / "sequence-connexion.svg")

if __name__ == "__main__":
    sortie = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
    sortie.mkdir(parents=True, exist_ok=True)
    for generer in (niveau_1, niveau_2, niveau_3, niveau_4, context_map, distillation, agregat, sequence_connexion):
        generer(sortie)
    print(f"8 diagrammes générés dans {sortie.resolve()}")
