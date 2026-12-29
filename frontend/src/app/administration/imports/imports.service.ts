import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { RapportImport } from './imports.models';

export type ResultatRapports = { rapports: RapportImport[] } | { erreur: string };
export type ResultatLancement = { rapport: RapportImport } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : réessayez dans quelques instants.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas de consulter les imports.';

/** Appels à l'API des imports : historique des rapports, et lancement d'un import sans attendre la nuit. */
@Injectable({ providedIn: 'root' })
export class ImportsService {
  private readonly http = inject(HttpClient);

  rapports(): Observable<ResultatRapports> {
    return this.http.get<RapportImport[]>('/api/imports').pipe(
      map((rapports): ResultatRapports => ({ rapports })),
      catchError((erreur: unknown) => of<ResultatRapports>({ erreur: this.messagePour(erreur) })),
    );
  }

  lancer(): Observable<ResultatLancement> {
    return this.http.post<RapportImport>('/api/imports', {}).pipe(
      map((rapport): ResultatLancement => ({ rapport })),
      catchError((erreur: unknown) => of<ResultatLancement>({ erreur: this.messagePour(erreur) })),
    );
  }

  private messagePour(erreur: unknown): string {
    return erreur instanceof HttpErrorResponse && erreur.status === 403
      ? MESSAGE_INTERDIT
      : MESSAGE_INDISPONIBLE;
  }
}
