import { test, expect, Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

/**
 * Contrôle automatique d'accessibilité (critères WCAG 2.1 A et AA, base du RGAA).
 * Ajouter chaque nouvel écran à la liste au fil des sprints.
 * Ce contrôle ne remplace pas l'audit manuel RGAA : il détecte environ un tiers des non-conformités.
 */
const ecrans: { nom: string; chemin: string; role: string | null }[] = [
  { nom: 'accueil', chemin: '/', role: null },
  { nom: 'connexion', chemin: '/connexion', role: null }, // US-01
  { nom: 'mon espace', chemin: '/espace', role: 'GESTIONNAIRE' }, // US-02
  { nom: 'saisie d’une demande', chemin: '/demandes/nouvelle', role: 'GESTIONNAIRE' }, // US-11
  { nom: 'fiche d’une demande', chemin: '/demandes/2027-000142', role: 'GESTIONNAIRE' }, // US-22
  { nom: 'fiche en lecture seule', chemin: '/demandes/2027-000142', role: 'RESPONSABLE_RESIDENCE' }, // US-03
  { nom: 'imports du patrimoine', chemin: '/administration/imports', role: 'ADMINISTRATEUR' }, // US-06
  { nom: 'régie et prestataires', chemin: '/administration/prestataires', role: 'ADMINISTRATEUR' }, // US-08
  { nom: 'journal d’audit', chemin: '/administration/journal-audit', role: 'ADMINISTRATEUR' }, // US-04
  { nom: 'utilisateurs', chemin: '/administration/utilisateurs', role: 'ADMINISTRATEUR' }, // US-07
  { nom: 'droits des locataires', chemin: '/administration/locataires', role: 'ADMINISTRATEUR' }, // US-05
  { nom: 'activation d’un compte', chemin: '/activation#jeton-du-lien', role: null }, // US-07
  {
    nom: 'fiche d’un prestataire',
    chemin: '/administration/prestataires/platrerie',
    role: 'ADMINISTRATEUR',
  }, // US-08
];

/**
 * Les écrans réservés aux personnes connectées sont contrôlés sans démarrer l'API :
 * on simule les deux réponses dont l'application a besoin pour afficher la page.
 */
/** Une demande dont la chaîne est entamée : la fiche affiche alors tous ses formulaires. */
const DEMANDE_DU_PLAFOND = {
  numero: '2027-000142',
  statut: 'QUALIFIEE',
  statutLibelle: 'Qualifiée',
  canal: 'TELEPHONE',
  categorie: 'PLOMBERIE',
  urgence: 'URGENTE',
  echeance: '2027-02-04T08:00:00Z',
  saisieLe: '2027-02-01T08:00:00Z',
  description: 'Tache au plafond de la salle de bain',
  logementId: '3f1c2a6e-8b0d-4c4e-9f6a-2d7b1e5c9a10',
  residenceId: null,
  partieCommune: null,
  interventions: [
    {
      ordre: 1,
      corpsDeMetier: 'PLOMBIER',
      statut: 'TERMINEE',
      creneauDebut: '2027-02-02T08:00:00Z',
      creneauFin: '2027-02-02T10:00:00Z',
      intervenantId: null,
    },
    {
      ordre: 2,
      corpsDeMetier: 'PLAQUISTE',
      statut: 'A_PLANIFIER',
      creneauDebut: null,
      creneauFin: null,
      intervenantId: null,
    },
  ],
  actionsPossibles: ['QUALIFIER', 'AJOUTER_INTERVENTION', 'PLANIFIER'],
};

/** Un import réussi avec une ligne écartée, et un import refusé : les deux issues sont contrôlées. */
const RAPPORTS_D_IMPORT = [
  {
    id: 'r2',
    demarreLe: '2027-02-02T01:00:00Z',
    fichier: 'export_patrimoine_20270202.csv',
    statut: 'REFUSE',
    statutLibelle: 'Refusé',
    lignesLues: 20,
    lignesCreees: 0,
    lignesMisesAJour: 0,
    lignesRejetees: 6,
    motif: '6 lignes sur 20 sont en anomalie, au-delà du seuil de 5 %',
    anomalies: [],
  },
  {
    id: 'r1',
    demarreLe: '2027-02-01T01:00:00Z',
    fichier: 'export_patrimoine_20270201.csv',
    statut: 'REUSSI',
    statutLibelle: 'Réussi',
    lignesLues: 20,
    lignesCreees: 19,
    lignesMisesAJour: 0,
    lignesRejetees: 1,
    motif: null,
    anomalies: [
      {
        numeroLigne: 21,
        motif: 'Type de logement inconnu, T1 à T6 attendu (colonne type_logement)',
      },
    ],
  },
];

/** Un prestataire avec un technicien : le contrat, les techniciens et la fin du contrat sont contrôlés. */
const PLATRERIE = {
  id: 'platrerie',
  nom: 'Plâtrerie Morel',
  type: 'PRESTATAIRE',
  actif: true,
  corpsDeMetier: ['PEINTRE', 'PLAQUISTE'],
  delais: { heuresImmediate: 4, heuresUrgente: 48, joursNormale: 20 },
  techniciens: [
    { id: 't1', nom: 'Morel', prenom: 'Julien', identifiant: 'julien.morel@platrerie-morel.fr' },
  ],
};
const REGIE = {
  ...PLATRERIE,
  id: 'regie',
  nom: 'Régie de Logis de l’Estuaire',
  type: 'REGIE',
  delais: null,
  corpsDeMetier: ['PLOMBIER'],
};

/** US-07 : un compte à vérifier, un compte en attente d'activation, et celui de l'administrateur. */
const COMPTES = [
  {
    id: 'c1',
    identifiant: 'paul.martin@logis-estuaire.fr',
    role: 'GESTIONNAIRE',
    roleLibelle: 'Gestionnaire',
    codeResidence: null,
    statut: 'ACTIF',
    derniereConnexion: '2026-10-01T09:00:00Z',
    joursSansConnexion: 125,
    aSignaler: true,
  },
  {
    id: 'c2',
    identifiant: 'julie.morel@logis-estuaire.fr',
    role: 'RESPONSABLE_RESIDENCE',
    roleLibelle: 'Responsable de résidence',
    codeResidence: 'CLF',
    statut: 'EN_ATTENTE_ACTIVATION',
    derniereConnexion: null,
    joursSansConnexion: null,
    aSignaler: false,
  },
  {
    id: 'c3',
    identifiant: 'claire.dubois@logis-estuaire.fr',
    role: 'ADMINISTRATEUR',
    roleLibelle: 'Administrateur',
    codeResidence: null,
    statut: 'ACTIF',
    derniereConnexion: '2027-02-03T09:15:00Z',
    joursSansConnexion: 0,
    aSignaler: false,
  },
];

async function simulerUnUtilisateurConnecte(page: Page, role = 'GESTIONNAIRE'): Promise<void> {
  await page.route('**/api/intervenants', (route) => route.fulfill({ json: [REGIE, PLATRERIE] }));
  await page.route('**/api/intervenants/platrerie', (route) => route.fulfill({ json: PLATRERIE }));
  await page.route('**/api/imports', (route) => route.fulfill({ json: RAPPORTS_D_IMPORT }));
  await page.route('**/api/audit?**', (route) =>
    route.fulfill({
      json: {
        entrees: [
          {
            survenueLe: '2027-02-03T09:15:00Z',
            auteur: 'claire.dubois@logis-estuaire.fr',
            auteurRole: 'GESTIONNAIRE',
            action: 'CONSULTATION_DEMANDE',
            actionLibelle: 'Consultation de la demande',
            objetType: 'DEMANDE',
            objetReference: '2027-000142',
          },
        ],
        page: 0,
        nombreDePages: 2,
        nombreDEntrees: 51,
      },
    }),
  );
  await page.route('**/api/demandes/2027-000142', (route) =>
    route.fulfill({ json: DEMANDE_DU_PLAFOND }),
  );
  await page.route('**/api/comptes', (route) => route.fulfill({ json: COMPTES }));
  await page.route('**/api/auth/csrf', (route) =>
    route.fulfill({ json: { nomEntete: 'X-XSRF-TOKEN', valeur: 'jeton' } }),
  );
  await page.route('**/api/auth/moi', (route) =>
    route.fulfill({
      json: { identifiant: 'claire.dubois@logis-estuaire.fr', role },
    }),
  );
}

for (const ecran of ecrans) {
  test(`l'écran ${ecran.nom} ne présente aucune non-conformité grave`, async ({ page }) => {
    await page.route('**/api/activation/invitation', (route) =>
      route.fulfill({
        json: {
          identifiant: 'julie.morel@logis-estuaire.fr',
          roleLibelle: 'Responsable de résidence',
          cleSecondFacteur: 'JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP',
          adresseEnrolement: 'otpauth://totp/Illico:julie?secret=JBSWY3DPEHPK3PXP&issuer=Illico',
        },
      }),
    );
    if (ecran.role) {
      await simulerUnUtilisateurConnecte(page, ecran.role);
    }
    await page.goto(ecran.chemin);
    await expect(page.locator('h1')).toBeVisible();

    const resultats = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
      .analyze();

    const graves = resultats.violations.filter(
      (v) => v.impact === 'critical' || v.impact === 'serious',
    );
    expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
  });
}

/** Les erreurs d'un formulaire envoyé incomplet doivent elles aussi être accessibles. */
test('les erreurs de la saisie d’une demande ne présentent aucune non-conformité grave', async ({
  page,
}) => {
  await simulerUnUtilisateurConnecte(page);
  await page.goto('/demandes/nouvelle');
  await page.getByRole('button', { name: 'Enregistrer la demande' }).click();
  await expect(page.getByRole('alert')).toBeVisible();

  const resultats = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();

  const graves = resultats.violations.filter(
    (v) => v.impact === 'critical' || v.impact === 'serious',
  );
  expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
});

/** US-07 : le formulaire de création d'un compte, envoyé incomplet, puis la demande de confirmation. */
test('la gestion des comptes reste accessible en création et en désactivation', async ({
  page,
}) => {
  await simulerUnUtilisateurConnecte(page, 'ADMINISTRATEUR');
  await page.goto('/administration/utilisateurs');
  await page.getByRole('button', { name: 'Créer un compte' }).click();
  await page.getByRole('button', { name: 'Créer et envoyer le lien' }).click();
  await expect(page.getByText('Choisissez un rôle.')).toBeVisible();
  const creation = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();

  await page.getByRole('button', { name: /^Désactiver le compte de paul/ }).click();
  await expect(page.getByRole('heading', { name: /Désactiver le compte/ })).toBeVisible();
  const desactivation = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();

  const graves = [...creation.violations, ...desactivation.violations].filter(
    (v) => v.impact === 'critical' || v.impact === 'serious',
  );
  expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
});

/** US-05 : la fiche d'un ancien locataire, et la confirmation de l'effacement envoyée sans code. */
test('les droits des locataires restent accessibles jusqu’à la confirmation de l’effacement', async ({
  page,
}) => {
  const lemoine = {
    id: 'l1',
    code: 'LOC-0142',
    civilite: 'Mme',
    nom: 'Lemoine',
    prenom: 'Odette',
    telephone: '0639980001',
    email: 'odette.lemoine@exemple.fr',
    enPlace: false,
    logement: {
      code: 'CLF-023',
      residence: 'Le Clos Fleuri',
      adresse: '12 rue des Lilas, 33700 Mérignac',
      batiment: null,
      etage: '2',
      porte: '23',
    },
  };
  await simulerUnUtilisateurConnecte(page, 'ADMINISTRATEUR');
  await page.route('**/api/locataires?**', (route) => route.fulfill({ json: [lemoine] }));
  await page.route('**/api/locataires/l1', (route) =>
    route.fulfill({ json: { locataire: lemoine, nombreDeDemandes: 2, aUnCompte: true } }),
  );
  await page.goto('/administration/locataires');
  await page.getByLabel('Nom, prénom ou code du locataire').fill('lemo');
  await page.getByRole('button', { name: 'Rechercher' }).click();
  await page.getByRole('button', { name: /^Ouvrir la fiche/ }).click();
  await page.getByRole('button', { name: 'Effacer ses données' }).click();
  await page.getByRole('button', { name: 'Effacer définitivement' }).click();
  await expect(page.getByText('Le code saisi ne correspond pas')).toBeVisible();

  const resultats = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  const graves = resultats.violations.filter(
    (v) => v.impact === 'critical' || v.impact === 'serious',
  );
  expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
});
