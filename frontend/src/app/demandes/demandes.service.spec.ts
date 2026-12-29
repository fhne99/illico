import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { DemandeVue, SaisieDemande } from './demandes.models';
import { DemandesService, ResultatSaisie } from './demandes.service';

const SAISIE: SaisieDemande = {
  canal: 'TELEPHONE',
  logementId: '3f1c2a6e-8b0d-4c4e-9f6a-2d7b1e5c9a10',
  description: 'Tache au plafond de la salle de bain',
  categorie: 'PLOMBERIE',
  urgence: 'URGENTE',
};

describe('Service des demandes', () => {
  let service: DemandesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(DemandesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('envoie la saisie à l’API et rend la demande créée', () => {
    let resultat: ResultatSaisie | undefined;
    service.saisirPourLeCompte(SAISIE).subscribe((r) => (resultat = r));

    const requete = http.expectOne('/api/demandes');
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual(SAISIE);
    requete.flush({ numero: '2027-000142' } as DemandeVue, { status: 201, statusText: 'Created' });

    expect(resultat).toEqual({ demande: { numero: '2027-000142' } });
  });

  /** Le message du domaine est rédigé pour le gestionnaire : il lui dit quoi corriger. */
  it('rend le message du domaine quand la demande est refusée', () => {
    let resultat: ResultatSaisie | undefined;
    service.saisirPourLeCompte(SAISIE).subscribe((r) => (resultat = r));

    http
      .expectOne('/api/demandes')
      .flush(
        { detail: 'Une demande concerne soit un logement, soit une partie commune' },
        { status: 400, statusText: 'Bad Request' },
      );

    expect(resultat).toEqual({
      erreur: 'Une demande concerne soit un logement, soit une partie commune',
    });
  });

  it('explique un refus de droits sans le confondre avec une erreur de saisie', () => {
    let resultat: ResultatSaisie | undefined;
    service.saisirPourLeCompte(SAISIE).subscribe((r) => (resultat = r));

    http.expectOne('/api/demandes').flush(null, { status: 403, statusText: 'Forbidden' });

    expect(resultat).toEqual({ erreur: expect.stringContaining('ne permet pas') });
  });

  /** Une panne ne doit pas laisser croire que la demande est enregistrée, ni que la saisie est fausse. */
  it('signale une panne en précisant que rien n’a été enregistré', () => {
    let resultat: ResultatSaisie | undefined;
    service.saisirPourLeCompte(SAISIE).subscribe((r) => (resultat = r));

    http.expectOne('/api/demandes').flush(null, { status: 503, statusText: 'Service Unavailable' });

    expect(resultat).toEqual({ erreur: expect.stringContaining('rien n’a été enregistré') });
  });

  /** US-22 : chaque action vise la sous-ressource métier de la demande et rend la demande à jour. */
  it('ajoute une intervention à la chaîne de la demande', () => {
    let resultat: ResultatSaisie | undefined;
    service.ajouterIntervention('2027-000142', 'PLAQUISTE').subscribe((r) => (resultat = r));

    const requete = http.expectOne('/api/demandes/2027-000142/interventions');
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual({ corpsDeMetier: 'PLAQUISTE' });
    requete.flush({ numero: '2027-000142' } as DemandeVue);

    expect(resultat).toEqual({ demande: { numero: '2027-000142' } });
  });

  /** Une action impossible dans l'état actuel (409) garde l'explication du domaine. */
  it('rend l’explication du domaine quand l’action est impossible maintenant', () => {
    let resultat: ResultatSaisie | undefined;
    service.cloturer('2027-000142').subscribe((r) => (resultat = r));

    http
      .expectOne('/api/demandes/2027-000142/cloture')
      .flush(
        { detail: 'Une demande au statut « Qualifiée » ne peut pas : être clôturée' },
        { status: 409, statusText: 'Conflict' },
      );

    expect(resultat).toEqual({
      erreur: 'Une demande au statut « Qualifiée » ne peut pas : être clôturée',
    });
  });

  it('signale une demande introuvable', () => {
    let resultat: ResultatSaisie | undefined;
    service.consulter('2027-999999').subscribe((r) => (resultat = r));

    http
      .expectOne('/api/demandes/2027-999999')
      .flush(null, { status: 404, statusText: 'Not Found' });

    expect(resultat).toEqual({ erreur: 'Aucune demande ne porte ce numéro.' });
  });
});
