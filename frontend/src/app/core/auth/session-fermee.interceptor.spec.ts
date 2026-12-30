import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { sessionFermeeInterceptor } from './session-fermee.interceptor';

describe('Session fermée par le serveur (US-07)', () => {
  let http: HttpTestingController;
  let client: HttpClient;
  let auth: AuthService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([sessionFermeeInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    client = TestBed.inject(HttpClient);
    auth = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    auth.chargerProfil().subscribe();
    http.expectOne('/api/auth/moi').flush({ identifiant: 'paul@x.fr', role: 'GESTIONNAIRE' });
  });

  afterEach(() => http.verify());

  it('ramène à la connexion quand une session ouverte est refusée', () => {
    client.get('/api/demandes').subscribe({ error: () => undefined });
    http.expectOne('/api/demandes').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.estConnecte()).toBe(false);
    expect(auth.sessionFermee()).toBe(true);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/connexion');
  });

  it('laisse la connexion traiter elle-même ses refus', () => {
    client.post('/api/auth/connexion', {}).subscribe({ error: () => undefined });
    http.expectOne('/api/auth/connexion').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.sessionFermee()).toBe(false);
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });
});
