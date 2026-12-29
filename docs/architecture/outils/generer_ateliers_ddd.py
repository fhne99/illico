"""Génère les supports des trois ateliers du DDD exploratoire, sur le scénario fil rouge d'Illico :
Event Storming, Domain Storytelling et Example Mapping.

Usage : python generer_ateliers_ddd.py <dossier de sortie>
"""
import re
import sys
from html import escape
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from generer_diagrammes_c4 import BLANC, FONCE, PERSONNE, TEXTE_TRAIT, TRAIT, Diagramme  # noqa: E402

# Couleurs habituelles des post-it, choisies claires pour garder un texte foncé lisible
ORANGE = "#ffd8a8"   # événement
BLEU = "#a5d8ff"     # commande
JAUNE = "#fff3bf"    # acteur
VIOLET = "#e5dbff"   # policy
VERT = "#d3f9d8"     # read model
ROSE = "#ffc9c9"     # hot spot / question
BORD_POSTIT = "#868e96"


def postit(d, x, y, w, h, fond, lignes, gras=False, taille=11.5):
    d.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="3" fill="{fond}" stroke="{BORD_POSTIT}"/>')
    debut = y + h / 2 - (len(lignes) - 1) * 8 + 4
    for i, ligne in enumerate(lignes):
        d.texte(x + w / 2, debut + i * 16, ligne, taille, gras, FONCE)


def legende_postits(d, x, y, elements):
    for fond, libelle in elements:
        d.out.append(f'<rect x="{x}" y="{y}" width="18" height="18" rx="3" fill="{fond}" stroke="{BORD_POSTIT}"/>')
        d.texte(x + 26, y + 14, libelle, 11.5, couleur="#1f1f1f", ancre="start")
        x += 52 + len(libelle) * 7


# =========================================================================
# Event Storming (niveau conception logicielle)
# =========================================================================
AGREGAT = "#fff9db"      # grand post-it jaune pâle
SYSTEME_EXTERNE = "#fcc2d7"
HOT_SPOT = "#e03131"     # rouge vif, collé en biais


def event_storming(dossier):
    """Mur d'Event Storming au niveau conception : acteur → commande → agrégat → événement → policy.

    Une seule frise chronologique, repliée sur plusieurs lignes pour tenir sur une page.
    Chaque groupe est une phrase du processus, dont les post-it se suivent de gauche à droite.
    Un chemin alternatif est collé sous l'élément d'où il part, comme sur un mur d'atelier.
    """
    # Élément : (type, texte, [acteur au-dessus de la commande], [hot spot en dessous])
    # Ligne : (groupes du chemin principal, chemin alternatif ou None)
    # Chemin alternatif : (indice du groupe, indice de l'élément d'où il part, légende, groupe)
    lignes = [
        (
            [
                # La locataire n'utilise pas Illico : son appel est un événement du métier, hors du logiciel
                [("commande", "Signaler par téléphone", "Locataire"), ("evenement", "Appel reçu")],
                [("commande", "Saisir pour le compte", "Gestionnaire"), ("agregat", "Demande"),
                 ("evenement", "Demande saisie")],
                # Autre entrée, sans intermédiaire : la locataire équipée saisit elle-même (US-10)
                [("commande", "Signaler en ligne", "Locataire"), ("agregat", "Demande"),
                 ("evenement", "Demande saisie")],
                [("lecture", "Tableau des demandes"), ("commande", "Qualifier", "Gestionnaire", "Jours fériés dans les délais ?"),
                 ("agregat", "Demande"), ("evenement", "Demande qualifiée")],
            ],
            (0, 1, "Si le gestionnaire ne peut pas traiter l'appel tout de suite :",
             [("commande", "Promettre un rappel", "Gestionnaire"), ("agregat", "Rappel"),
              ("evenement", "Rappel promis", None, "Rappel oublié : qui est alerté ?"),
              ("policy", "À l'heure promise, alerter le gestionnaire")]),
        ),
        (
            [
                [("commande", "Ajouter une intervention", "Gestionnaire", "Ordre connu dès le départ ?"), ("agregat", "Demande"),
                 ("evenement", "Intervention ajoutée")],
                [("lecture", "Agenda de l'intervenant"), ("commande", "Planifier l'intervention", "Gestionnaire"),
                 ("agregat", "Demande"), ("evenement", "Intervention planifiée"),
                 ("policy", "Prévenir le locataire du rendez-vous"), ("commande", "Envoyer l'avis de passage"),
                 ("externe", "Service de mail"), ("evenement", "Avis de passage envoyé", None, "Pas d'e-mail : quel canal ?")],
            ],
            None,
        ),
        (
            [
                [("commande", "Démarrer l'intervention", "Technicien"), ("agregat", "Demande"),
                 ("evenement", "Intervention démarrée")],
                [("commande", "Terminer l'intervention", "Technicien"), ("agregat", "Demande"),
                 ("evenement", "Intervention terminée"), ("policy", "S'il en reste une : la planifier (↺)")],
                [("commande", "Clôturer", "Gestionnaire", "Qui confirme la résolution ?"), ("agregat", "Demande"),
                 ("evenement", "Demande close"), ("policy", "Demander l'avis du locataire")],
            ],
            (0, 0, "Au rendez-vous, si la locataire est absente (au lieu de démarrer) :",
             [("commande", "Signaler l'absence", "Technicien", "Déplacement facturé ?"), ("agregat", "Demande"),
              ("evenement", "Absence constatée"), ("policy", "Remettre à planifier (↺)")]),
        ),
        (
            [
                [("commande", "Donner son avis", "Locataire"), ("agregat", "Demande"), ("evenement", "Avis donné")],
            ],
            None,
        ),
    ]
    couleurs = {"commande": BLEU, "agregat": AGREGAT, "evenement": ORANGE, "policy": VIOLET,
                "lecture": VERT, "externe": SYSTEME_EXTERNE}
    L, HP, PAS, ECART = 104, 84, 116, 40   # largeur et hauteur d'un post-it, pas entre post-it, écart entre phrases
    BANDE = 190           # hauteur d'une bande de post-it : acteur, post-it, point chaud
    DECALAGE_BRANCHE = 60  # espace entre le chemin principal et un chemin alternatif
    W = 1720
    hauteurs = [30 + BANDE + (DECALAGE_BRANCHE + BANDE if branche else 0) + 45 for _, branche in lignes]
    H = 90 + sum(hauteurs) + 60
    d = Diagramme(
        W, H,
        "Illico – Event Storming du scénario du plafond",
        "Event Storming au niveau conception logicielle. Chaque commande, décidée par un acteur, est reçue par un "
        "agrégat qui produit un événement ; les policies disent ce qui doit suivre et les read models éclairent "
        "les décisions. L'agrégat Demande reçoit toutes les commandes du cycle de vie ; l'agrégat Rappel reçoit "
        "les rappels promis ; la locataire signale le problème par téléphone ou en ligne, et donne son avis après "
        "la clôture ; le service de mail est un système externe. La frise chronologique est repliée sur plusieurs "
        "lignes ; deux chemins alternatifs, le rappel promis et la locataire absente, sont collés sous l'élément "
        "d'où ils partent. Six points chauds restent à trancher.",
    )
    d.texte(30, 34, "Event Storming : du plafond taché à la demande close", 18, True, "#1f1f1f", "start")
    d.texte(30, 56, "Niveau conception logicielle · acteur → commande → agrégat → événement → policy · "
            "le temps s'écoule de gauche à droite, puis ligne après ligne", 12, couleur=TEXTE_TRAIT, ancre="start")

    def fleche(x1, y1, x2, y2, pointilles=False):
        motif = ' stroke-dasharray="5 4"' if pointilles else ""
        d.out.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#495057" stroke-width="1.4"{motif} '
                     f'marker-end="url(#fleche)"/>')

    def dessiner_groupe(groupe, x, yp):
        """Dessine une phrase à partir de x ; yp est le haut des post-it. Renvoie les abscisses des éléments et la fin."""
        positions, precedent = [], None
        for element in groupe:
            genre, texte = element[0], element[1]
            acteur = element[2] if len(element) > 2 else None
            chaud = element[3] if len(element) > 3 else None
            if precedent is not None:
                fleche(precedent, yp + HP / 2, x - 3, yp + HP / 2)
            largeur = L + 20 if genre == "agregat" else L
            hauteur = HP + 30 if genre == "agregat" else HP
            haut = yp - 15 if genre == "agregat" else yp
            lignes_texte, courante = [], ""
            for mot in texte.split(" "):
                essai = (courante + " " + mot).strip()
                if len(essai) * 6.9 > largeur - 12 and courante:
                    lignes_texte.append(courante)
                    courante = mot
                else:
                    courante = essai
            lignes_texte.append(courante)
            postit(d, x, haut, largeur, hauteur, couleurs[genre], lignes_texte,
                   gras=genre in ("evenement", "agregat"), taille=12 if genre == "agregat" else 11.5)
            if acteur:
                postit(d, x + 10, yp - 46, largeur - 20, 34, JAUNE, [acteur], taille=11)
            if chaud:
                cx, cy = x + largeur / 2, yp + HP + 44
                d.out.append(f'<g transform="rotate(-4 {cx} {cy})">')
                # Coupure équilibrée en deux lignes, sans jamais isoler le point d'interrogation
                mots_c = chaud.replace(" ?", "\u00a0?").replace(" :", "\u00a0:").split(" ")
                coupe = min(range(1, len(mots_c)), key=lambda k: abs(
                    len(" ".join(mots_c[:k])) - len(" ".join(mots_c[k:]))))
                postit(d, x - 4, cy - 26, largeur + 8, 52, HOT_SPOT,
                       [" ".join(mots_c[:coupe]), " ".join(mots_c[coupe:])], taille=11)
                d.out.append("</g>")
            positions.append((x, largeur))
            precedent = x + largeur
            x += largeur + (PAS - L)
        return positions, x

    y0 = 90
    for n, (groupes, branche) in enumerate(lignes):
        yp = y0 + 30 + 56   # haut des post-it du chemin principal, sous les acteurs
        x = 30
        positions = []
        for groupe in groupes:
            pos, x = dessiner_groupe(groupe, x, yp)
            positions.append(pos)
            x += ECART
        if n < len(lignes) - 1:
            d.texte(x - ECART + 14, yp + HP / 2 + 5, "suite →", 12, True, TEXTE_TRAIT, "start")
        if n > 0:
            d.texte(30, y0 + 16, "← suite de la ligne précédente", 11.5, False, TEXTE_TRAIT, "start")
        if branche:
            i_groupe, i_element, legende, groupe_alt = branche
            xs, largeur = positions[i_groupe][i_element]
            yb = yp + BANDE + DECALAGE_BRANCHE   # haut des post-it du chemin alternatif
            d.texte(xs, yb - 62, legende, 12, True, "#1f1f1f", "start")
            # Trait pointillé : le chemin alternatif part de cet élément du chemin principal
            fleche(xs + largeur / 2, yp + HP + 4, xs + largeur / 2, yb - 76, pointilles=True)
            dessiner_groupe(groupe_alt, xs, yb)
        y0 += hauteurs[n]

    # Les post-it rouges : texte blanc pour le contraste
    for i, ligne in enumerate(d.out):
        if f'fill="{HOT_SPOT}"' in ligne:
            j = i + 1
            while j < len(d.out) and d.out[j].startswith("<text"):
                d.out[j] = d.out[j].replace(f'fill="{FONCE}"', f'fill="{BLANC}"')
                j += 1

    yl = H - 40
    legende_postits(d, 30, yl, [(ORANGE, "Événement"), (BLEU, "Commande"), (JAUNE, "Acteur"),
                                (AGREGAT, "Agrégat"), (VIOLET, "Policy"), (VERT, "Read model"),
                                (SYSTEME_EXTERNE, "Système externe"), (HOT_SPOT, "Hot spot")])
    d.out.append(f'<line x1="1300" y1="{yl + 9}" x2="1340" y2="{yl + 9}" stroke="#495057" stroke-width="1.4" '
                 f'stroke-dasharray="5 4"/>')
    d.texte(1348, yl + 14, "Départ d'un chemin alternatif", 11.5, couleur="#1f1f1f", ancre="start")
    d.enregistrer(dossier / "atelier-event-storming.svg")


# =========================================================================
# Domain Storytelling
# =========================================================================
def silhouette(d, cx, cy, nom):
    """Pictogramme d'acteur, son nom en dessous."""
    d.out.append(f'<circle cx="{cx}" cy="{cy - 14}" r="10" fill="{PERSONNE}"/>')
    d.out.append(f'<path d="M{cx - 18} {cy + 16} Q{cx} {cy - 12} {cx + 18} {cy + 16} Z" fill="{PERSONNE}"/>')
    for i, ligne in enumerate(nom.split("\n")):
        d.texte(cx, cy + 34 + i * 15, ligne, 12 if i == 0 else 11, i == 0, FONCE)


def objet_metier(d, cx, cy, nom):
    """Work object : un rectangle blanc qui porte son nom. Renvoie ses demi-dimensions."""
    lignes = nom.split("\n")
    w = max(len(ligne) for ligne in lignes) * 7.2 + 26
    h = 22 + 16 * len(lignes)
    d.out.append(f'<rect x="{cx - w / 2}" y="{cy - h / 2}" width="{w}" height="{h}" rx="4" fill="{BLANC}" '
                 f'stroke="{FONCE}" stroke-width="1.4"/>')
    for i, ligne in enumerate(lignes):
        d.texte(cx, cy - (len(lignes) - 1) * 8 + 4.5 + i * 16, ligne, 12, True, FONCE)
    return w / 2, h / 2


def bord(x1, y1, x2, y2, demi_l, demi_h):
    """Point où le segment qui part du centre (x1, y1) vers (x2, y2) sort d'un rectangle centré en (x1, y1)."""
    dx, dy = x2 - x1, y2 - y1
    t = min(demi_l / abs(dx) if dx else float("inf"), demi_h / abs(dy) if dy else float("inf"))
    return x1 + dx * t, y1 + dy * t


def etiquette(d, x, y, texte, gras=False):
    """Texte posé sur un fond blanc, lisible même au-dessus d'un trait."""
    for i, ligne in enumerate(texte.split("\n")):
        yl = y + i * 15
        largeur = len(ligne) * 6.6 + 10
        d.out.append(f'<rect x="{x - largeur / 2}" y="{yl - 12}" width="{largeur}" height="16" rx="3" fill="{BLANC}" '
                     f'opacity="0.92"/>')
        d.texte(x, yl, ligne, 11.5, gras, FONCE)


def recit(dossier, fichier, largeur, hauteur, titre, sous_titre, description, acteurs, phrases):
    """Dessine un récit de Domain Storytelling.

    acteurs : {nom: (x, y)} — chaque acteur n'apparaît qu'une fois (règle 1 du cours).
    phrases : (n°, acteur, activité, work object, position du work object, position de l'étiquette,
               [liaison, destinataire, position de la liaison]) — un même work object peut être
               dessiné plusieurs fois, une par activité (règle 2).
    """
    d = Diagramme(largeur, hauteur, titre, description)
    d.out.insert(4, f'<defs><marker id="pleine2" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" '
                    f'markerHeight="8" orient="auto"><path d="M0 0L10 5L0 10z" fill="{FONCE}"/></marker></defs>')
    d.texte(30, 32, titre.split(" – ", 1)[1], 17, True, "#1f1f1f", "start")
    d.texte(30, 52, sous_titre, 11.5, couleur=TEXTE_TRAIT, ancre="start")
    traits, dessins = [], []

    def trait(x1, y1, x2, y2):
        traits.append(f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{FONCE}" '
                      f'stroke-width="1.4" marker-end="url(#pleine2)"/>')

    # Bloc pictogramme + nom, décalé vers le bas : les flèches s'arrêtent à son bord sans couper le nom
    ACTEUR, DECALAGE = (52, 44), 12
    for phrase in phrases:
        n, acteur, activite, objet, (ox, oy), (ex, ey) = phrase[:6]
        ax, ay = acteurs[acteur]
        lignes = objet.split("\n")
        demi_l = max(len(ligne) for ligne in lignes) * 3.6 + 13
        demi_h = 11 + 8 * len(lignes)
        x1, y1 = bord(ax, ay + DECALAGE, ox, oy, *ACTEUR)
        x2, y2 = bord(ox, oy, ax, ay, demi_l + 3, demi_h + 3)
        trait(x1, y1, x2, y2)
        dessins.append(("objet", ox, oy, objet))
        dessins.append(("activite", ex, ey, activite, n))
        if len(phrase) > 6:
            liaison, destinataire, (lx, ly) = phrase[6:]
            bx, by = acteurs[destinataire]
            x3, y3 = bord(ox, oy, bx, by, demi_l, demi_h)
            x4, y4 = bord(bx, by + DECALAGE, ox, oy, ACTEUR[0] + 4, ACTEUR[1] + 4)
            trait(x3, y3, x4, y4)
            dessins.append(("liaison", lx, ly, liaison))
    d.out.extend(traits)
    for nom, (x, y) in acteurs.items():
        silhouette(d, x, y, nom)
    for element in dessins:
        if element[0] == "objet":
            objet_metier(d, *element[1:])
    for element in dessins:
        if element[0] == "activite":
            _, x, y, texte, n = element
            etiquette(d, x, y, texte)
            premiere = texte.split("\n")[0]
            xc = x - (len(premiere) * 6.6 + 10) / 2 - 14
            d.out.append(f'<circle cx="{xc}" cy="{y - 4}" r="12" fill="{PERSONNE}"/>')
            d.texte(xc, y + 0.5, str(n), 12, True, BLANC)
        elif element[0] == "liaison":
            etiquette(d, element[1], element[2], element[3])

    yl = hauteur - 34
    silhouette(d, 50, yl - 4, "")
    d.texte(80, yl + 4, "Acteur : la personne qui agit", 11.5, couleur="#1f1f1f", ancre="start")
    objet_metier(d, 330, yl, "Objet")
    d.texte(372, yl + 4, "Work object : ce sur quoi porte l'action", 11.5, couleur="#1f1f1f", ancre="start")
    d.out.append(f'<line x1="640" y1="{yl}" x2="700" y2="{yl}" stroke="{FONCE}" stroke-width="1.4" marker-end="url(#pleine2)"/>')
    d.texte(712, yl + 4, "Activité", 11.5, couleur="#1f1f1f", ancre="start")
    d.out.append(f'<circle cx="800" cy="{yl}" r="11" fill="{PERSONNE}"/>')
    d.texte(800, yl + 4, "n", 11, True, BLANC)
    d.texte(820, yl + 4, "Numéro de séquence : l'ordre chronologique", 11.5, couleur="#1f1f1f", ancre="start")
    d.enregistrer(dossier / fichier)


def domain_storytelling(dossier):
    """Deux récits sur le même scope (traitement d'une demande, du signalement à la clôture).

    Règles du cours : un acteur n'est dessiné qu'une fois ; un work object peut l'être autant de fois
    qu'une action porte sur lui ; pas de conditionnel, donc un récit pour le cas nominal et un autre
    pour l'absence au rendez-vous. Les récits restent dans le langage du métier : le logiciel n'y
    apparaît pas.
    """
    lemoine, gestionnaire = "Mme Lemoine\nlocataire", "M. Bernard\ngestionnaire"
    plombier, plaquiste = "Plombier\nde la régie", "Plaquiste\nprestataire"
    recit(
        dossier, "atelier-domain-storytelling-1-plafond.svg", 1500, 900,
        "Illico – Domain Storytelling, récit 1 : le plafond taché",
        "Scope : traitement d'une demande, du signalement à la clôture · cas nominal, sans conditionnel · "
        "Mme Lemoine, 82 ans, n'a pas de compte en ligne",
        "Récit en onze phrases. Mme Lemoine signale une tache au plafond à M. Bernard, son gestionnaire. "
        "Il enregistre la demande, la qualifie, y ajoute l'intervention du plombier puis celle du plaquiste. "
        "Il planifie l'intervention du plombier et envoie l'avis de passage ; le plombier répare la fuite et "
        "termine son intervention. Il planifie ensuite celle du plaquiste et envoie un nouvel avis ; le plaquiste "
        "rebouche le plafond et termine. M. Bernard clôture la demande.",
        {lemoine: (130, 470), gestionnaire: (750, 470), plombier: (1360, 250), plaquiste: (1360, 690)},
        [
            (1, lemoine, "signale par téléphone", "une tache\nau plafond", (430, 330), (300, 395),
             "à", gestionnaire, (600, 400)),
            (2, gestionnaire, "enregistre", "la demande", (480, 150), (600, 290)),
            (3, gestionnaire, "qualifie : plomberie,\nurgente", "la demande", (750, 120), (750, 230)),
            (4, gestionnaire, "y ajoute l'intervention du\nplombier, puis du plaquiste", "la demande",
             (1030, 150), (930, 290)),
            (5, gestionnaire, "planifie mardi 9 h", "l'intervention\ndu plombier", (1080, 370), (930, 400),
             "avec", plombier, (1230, 330)),
            (6, gestionnaire, "envoie", "l'avis de passage\n(mardi 9 h)", (430, 560), (600, 500),
             "à", lemoine, (270, 535)),
            (7, plombier, "répare la fuite\net termine", "l'intervention\ndu plombier", (1360, 80), (1430, 160)),
            (8, gestionnaire, "planifie jeudi 14 h", "l'intervention\ndu plaquiste", (1080, 580), (930, 545),
             "avec", plaquiste, (1230, 620)),
            (9, gestionnaire, "envoie", "l'avis de passage\n(jeudi 14 h)", (430, 700), (610, 610),
             "à", lemoine, (250, 610)),
            (10, plaquiste, "rebouche le plafond\net termine", "l'intervention\ndu plaquiste", (1360, 830),
             (1430, 770)),
            (11, gestionnaire, "clôture", "la demande", (750, 790), (750, 680)),
        ],
    )
    recit(
        dossier, "atelier-domain-storytelling-2-absence.svg", 1500, 640,
        "Illico – Domain Storytelling, récit 2 : la locataire absente",
        "Même scope, cas négatif raconté à part (pas de conditionnel) · la demande est déjà qualifiée, "
        "avec l'intervention du plombier à planifier",
        "Récit en six phrases. M. Bernard planifie l'intervention du plombier mardi à 9 h et envoie l'avis de "
        "passage à Mme Lemoine. Le plombier trouve porte close et signale l'absence sur son intervention. "
        "M. Bernard propose par téléphone un nouveau créneau à Mme Lemoine, replanifie l'intervention "
        "jeudi à 14 h avec le plombier et envoie un nouvel avis de passage.",
        {lemoine: (130, 290), gestionnaire: (750, 290), plombier: (1360, 290)},
        [
            (1, gestionnaire, "planifie mardi 9 h", "l'intervention\ndu plombier", (1060, 110), (890, 180),
             "avec", plombier, (1230, 180)),
            (2, gestionnaire, "envoie", "l'avis de passage\n(mardi 9 h)", (430, 110), (610, 180),
             "à", lemoine, (260, 180)),
            (3, plombier, "trouve porte close et\nsignale l'absence sur", "l'intervention\ndu plombier",
             (1060, 290), (1215, 335)),
            (4, gestionnaire, "propose par téléphone", "un nouveau créneau\n(jeudi 14 h)",
             (430, 290), (600, 335), "à", lemoine, (260, 335)),
            (5, gestionnaire, "replanifie jeudi 14 h", "l'intervention\ndu plombier", (1060, 470), (890, 410),
             "avec", plombier, (1230, 410)),
            (6, gestionnaire, "envoie", "l'avis de passage\n(jeudi 14 h)", (430, 470), (610, 410),
             "à", lemoine, (260, 410)),
        ],
    )


# =========================================================================
# Example Mapping (US-24 et US-30)
# =========================================================================
def couper(texte, largeur_car):
    """Coupe un texte en lignes d'au plus largeur_car caractères, sans couper les mots."""
    lignes = []
    for paragraphe in texte.split("\n"):
        courante = ""
        for mot in paragraphe.split(" "):
            essai = (courante + " " + mot).strip()
            if len(essai) > largeur_car and courante:
                lignes.append(courante)
                courante = mot
            else:
                courante = essai
        lignes.append(courante)
    return lignes


def carte(d, x, y, w, fond, texte, gras_debut=False, taille=11.5):
    """Carte d'Example Mapping ; les mots-clés Given / When / Then sont en gras. Renvoie sa hauteur."""
    # Espaces insécables dans les courtes expressions entre guillemets : « à reprogrammer » ne se coupe pas
    texte = re.sub(r"« [^»]{1,22} »", lambda m: m.group(0).replace(" ", "\u00a0"), texte)
    lignes = couper(texte, int((w - 20) / (taille * 0.56)))
    h = 16 + 16 * len(lignes)
    d.out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="3" fill="{fond}" stroke="{BORD_POSTIT}"/>')
    for i, ligne in enumerate(lignes):
        yl = y + 22 + i * 16
        mot = ligne.split(" ")[0]
        if mot in ("Given", "When", "Then", "And") or (gras_debut and i == 0):
            reste = ligne[len(mot):] if not (gras_debut and i == 0) else ""
            debut = mot if reste or not gras_debut else ligne
            d.out.append(f'<text x="{x + 10}" y="{yl}" font-size="{taille}" fill="{FONCE}">'
                         f'<tspan font-weight="bold">{escape(debut)}</tspan>{escape(reste)}</text>')
        else:
            d.texte(x + 10, yl, ligne, taille, False, FONCE, "start")
    return h


def carte_exemple(regles, questions, us, histoire, fichier, titre, description, bilan):
    def dessiner(dossier):
        COL, ECART_COL, X0 = 330, 22, 30
        x_questions = X0 + len(regles) * (COL + ECART_COL) + 18
        W = x_questions + 300 + 30

        def hauteur_colonne(regle, exemples):
            h = 16 + 16 * len(couper(regle, int((COL - 20) / 6.44)))
            for ex in exemples:
                h += 12 + 16 + 16 * len(couper(ex, int((COL - 20) / 6.44)))
            return h
        h_max = max(hauteur_colonne(r, e) for r, e in regles)
        h_q = sum(28 + 16 * len(couper(q, int((300 - 20) / 6.44))) for q in questions)
        H = 200 + max(h_max, h_q) + 110
        d = Diagramme(W, H, titre, description)
        d.texte(30, 32, titre.split(" – ", 1)[1], 17, True, "#1f1f1f", "start")
        d.texte(30, 52, "Une story (jaune), ses règles (bleu), un ou plusieurs exemples par règle en Given / When / "
                "Then (vert), les questions en suspens (rouge)", 11.5, couleur=TEXTE_TRAIT, ancre="start")
        carte(d, X0, 72, W - 60, JAUNE, us + " · " + histoire, gras_debut=False, taille=12.5)
        y0 = 170
        for i, (regle, exemples) in enumerate(regles):
            x = X0 + i * (COL + ECART_COL)
            y = y0 + carte(d, x, y0, COL, BLEU, regle) + 12
            for ex in exemples:
                y += carte(d, x + 12, y, COL - 12, VERT, ex) + 12
        d.texte(x_questions, y0 - 10, "Questions en suspens", 12, True, "#1f1f1f", "start")
        y = y0
        for q in questions:
            y += carte(d, x_questions, y, 300, ROSE, q) + 12
        d.texte(30, H - 78, bilan, 11.5, couleur=TEXTE_TRAIT, ancre="start")
        legende_postits(d, 30, H - 50, [(JAUNE, "User story"), (BLEU, "Règle (critère d'acceptation)"),
                                        (VERT, "Exemple (Given / When / Then)"), (ROSE, "Question en suspens")])
        d.enregistrer(dossier / fichier)
    return dessiner


example_mapping_us24 = carte_exemple(
    regles=[
        ("Chaque niveau d'urgence a un délai paramétrable", [
            "Given le délai « immédiate » est de 24 h\nWhen une fuite d'eau est qualifiée immédiate lundi à 10 h"
            "\nThen l'échéance est mardi à 10 h",
            "Given le délai « urgente » est de 72 h\nWhen le plafond taché est qualifié urgent lundi à 10 h"
            "\nThen l'échéance est jeudi à 10 h",
            "Given le responsable passe le délai « urgente » de 72 h à 48 h\nWhen une demande est qualifiée "
            "urgente lundi à 10 h\nThen l'échéance est mercredi à 10 h",
        ]),
        ("Le délai court à partir de la qualification", [
            "Given une demande saisie lundi à 10 h\nWhen elle est qualifiée urgente mardi à 9 h\nThen l'échéance "
            "est vendredi à 9 h",
            "Given une demande déjà qualifiée urgente\nWhen elle est requalifiée urgente, sans changer d'urgence"
            "\nThen son échéance ne bouge pas",
        ]),
        ("Une demande en retard apparaît en alerte, en tête du tableau", [
            "Given une demande non close dont l'échéance était hier à 18 h\nWhen le gestionnaire ouvre le tableau"
            "\nThen elle est en tête, signalée « en retard »",
            "Given deux demandes en retard, de 3 jours et de 1 jour\nWhen le gestionnaire ouvre le tableau"
            "\nThen celle de 3 jours est la première",
            "Given une demande close après son échéance\nWhen le gestionnaire ouvre le tableau\nThen elle "
            "n'est pas en alerte",
        ]),
    ],
    questions=[
        "Demande courante : « 30 jours » (critère de la story) ou « 15 jours ouvrés » (règle du modèle) ?",
        "Les jours fériés comptent-ils dans les délais ?",
        "Si un délai change, les demandes en cours gardent-elles leur échéance ?",
        "Une demande en retard non qualifiée (encore « nouvelle ») est-elle en alerte ?",
    ],
    us="US-24 Délais selon l'urgence",
    histoire="En tant que responsable du service technique, je veux que chaque demande ait un délai selon son "
             "urgence afin que les urgences ne soient jamais oubliées.",
    fichier="atelier-example-mapping-us24.svg",
    titre="Illico – Example Mapping de US-24 : délais selon l'urgence",
    description="Example Mapping de US-24. Trois règles : un délai paramétrable par niveau d'urgence ; un délai "
                "qui court à partir de la qualification ; une alerte en tête du tableau pour les demandes en retard. "
                "Huit exemples en Given / When / Then. Quatre questions en suspens, dont l'écart entre 30 jours et "
                "15 jours ouvrés pour une demande courante et la prise en compte des jours fériés.",
    bilan="Trois règles et huit exemples : la story est de bonne taille. Les quatre questions sont à trancher "
          "avec le Product Owner avant de terminer la story.",
)

example_mapping_us30 = carte_exemple(
    regles=[
        ("L'absence se signale avec un commentaire ou une photo, et l'intervention passe « à reprogrammer »", [
            "Given l'intervention du plombier est planifiée mardi à 9 h\nWhen le plombier signale l'absence avec "
            "le commentaire « porte close, pas de réponse »\nThen l'intervention passe « à reprogrammer »",
            "Given la même intervention\nWhen le plombier signale l'absence avec la photo de l'avis de passage "
            "laissé sur la porte\nThen l'intervention passe « à reprogrammer »",
            "Given la même intervention\nWhen le plombier signale l'absence sans commentaire ni photo\nThen le "
            "signalement est refusé, avec un message qui dit quoi ajouter",
        ]),
        ("Le gestionnaire est alerté", [
            "Given une absence signalée mardi à 9 h 20\nWhen M. Bernard ouvre Illico\nThen il voit l'alerte : "
            "Mme Lemoine absente, intervention du plombier à reprogrammer",
        ]),
        ("L'absence est comptée pour l'indicateur de taux d'absence", [
            "Given 20 rendez-vous en mars, dont 2 où le locataire était absent\nWhen le responsable consulte "
            "l'indicateur de mars\nThen le taux d'absence est de 10 %",
            "Given une intervention manquée puis réalisée au rendez-vous suivant\nWhen on compte les absences"
            "\nThen elle compte 1 absence pour 2 rendez-vous",
        ]),
    ],
    questions=[
        "« À reprogrammer » (critère de la story) ou « à planifier » (statut du modèle) : quel terme unique ?",
        "Le déplacement inutile est-il facturé au locataire ?",
        "Comment le gestionnaire est-il alerté : dans Illico, par e-mail, les deux ?",
        "Le locataire est-il prévenu que son absence a été constatée ?",
    ],
    us="US-30 Gestion de l'absence du locataire",
    histoire="En tant que technicien, je veux signaler que le locataire est absent afin que l'intervention "
             "soit reprogrammée.",
    fichier="atelier-example-mapping-us30.svg",
    titre="Illico – Example Mapping de US-30 : absence du locataire",
    description="Example Mapping de US-30. Trois règles : l'absence se signale avec un commentaire ou une photo et "
                "l'intervention passe à reprogrammer ; le gestionnaire est alerté ; l'absence est comptée pour le "
                "taux d'absence. Six exemples en Given / When / Then. Quatre questions en suspens, dont le terme "
                "à retenir entre « à reprogrammer » et « à planifier » et la facturation du déplacement.",
    bilan="Trois règles et six exemples : la story est de bonne taille. Les quatre questions sont à trancher "
          "avec le Product Owner avant de terminer la story.",
)


def example_mapping(dossier):
    example_mapping_us24(dossier)
    example_mapping_us30(dossier)


if __name__ == "__main__":
    sortie = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
    sortie.mkdir(parents=True, exist_ok=True)
    for generer in (event_storming, domain_storytelling, example_mapping):
        generer(sortie)
    print(f"3 supports d'atelier générés dans {sortie.resolve()}")
