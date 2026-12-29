import { test, expect, Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

/**
 * Contrôle automatique d'accessibilité (critères WCAG 2.1 A et AA, base du RGAA).
 * Ajouter chaque nouvel écran à la liste au fil des sprints.
 * Ce contrôle ne remplace pas l'audit manuel RGAA : il détecte environ un tiers des non-conformités.
 */
const ecrans = [
  { nom: 'accueil', chemin: '/', connecte: false },
  { nom: 'connexion', chemin: '/connexion', connecte: false }, // US-01
  { nom: 'mon espace', chemin: '/espace', connecte: true }, // US-02
  { nom: 'saisie d’une demande', chemin: '/demandes/nouvelle', connecte: true }, // US-11
  { nom: 'fiche d’une demande', chemin: '/demandes/2027-000142', connecte: true }, // US-22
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

async function simulerUnGestionnaireConnecte(page: Page): Promise<void> {
  await page.route('**/api/demandes/2027-000142', (route) =>
    route.fulfill({ json: DEMANDE_DU_PLAFOND }),
  );
  await page.route('**/api/auth/csrf', (route) =>
    route.fulfill({ json: { nomEntete: 'X-XSRF-TOKEN', valeur: 'jeton' } }),
  );
  await page.route('**/api/auth/moi', (route) =>
    route.fulfill({
      json: { identifiant: 'claire.dubois@logis-estuaire.fr', role: 'GESTIONNAIRE' },
    }),
  );
}

for (const ecran of ecrans) {
  test(`l'écran ${ecran.nom} ne présente aucune non-conformité grave`, async ({ page }) => {
    if (ecran.connecte) {
      await simulerUnGestionnaireConnecte(page);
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
  await simulerUnGestionnaireConnecte(page);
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
