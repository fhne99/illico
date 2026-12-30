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
