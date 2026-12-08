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
  { nom: 'mon espace', chemin: '/espace', connecte: true },
  { nom: 'saisie d’une demande', chemin: '/demandes/nouvelle', connecte: true }, // US-11
];

/**
 * Les écrans réservés aux personnes connectées sont contrôlés sans démarrer l'API :
 * on simule les deux réponses dont l'application a besoin pour afficher la page.
 */
async function simulerUnGestionnaireConnecte(page: Page): Promise<void> {
  await page.route('**/api/auth/csrf', (route) => route.fulfill({ json: { nomEntete: 'X-XSRF-TOKEN', valeur: 'jeton' } }));
  await page.route('**/api/auth/moi', (route) =>
    route.fulfill({ json: { identifiant: 'claire.dubois@logis-estuaire.fr', role: 'GESTIONNAIRE' } }),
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

    const graves = resultats.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
    expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
  });
}

/** Les erreurs d'un formulaire envoyé incomplet doivent elles aussi être accessibles. */
test('les erreurs de la saisie d’une demande ne présentent aucune non-conformité grave', async ({ page }) => {
  await simulerUnGestionnaireConnecte(page);
  await page.goto('/demandes/nouvelle');
  await page.getByRole('button', { name: 'Enregistrer la demande' }).click();
  await expect(page.getByRole('alert')).toBeVisible();

  const resultats = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();

  const graves = resultats.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
  expect(graves, graves.map((v) => `${v.id} : ${v.help}`).join('\n')).toEqual([]);
});
