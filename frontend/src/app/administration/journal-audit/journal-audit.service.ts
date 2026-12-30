import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { FiltresAudit, PageJournalAudit } from './journal-audit.models';

export type ResultatJournal = { page: PageJournalAudit } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : réessayez dans quelques instants.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas de consulter le journal d’audit.';

/** US-04 : lecture du journal d'audit. L'API n'offre aucune écriture. */
@Injectable({ providedIn: 'root' })
export class JournalAuditService {
  private readonly http = inject(HttpClient);

  rechercher(filtres: FiltresAudit, page: number): Observable<ResultatJournal> {
    let params = new HttpParams().set('page', page);
    for (const [cle, valeur] of Object.entries(filtres)) {
      const texte = typeof valeur === 'string' ? valeur.trim() : '';
      if (texte) {
        params = params.set(cle, texte);
      }
    }
    return this.http.get<PageJournalAudit>('/api/audit', { params }).pipe(
      map((resultat): ResultatJournal => ({ page: resultat })),
      catchError((erreur: unknown) =>
        of<ResultatJournal>({
          erreur:
            erreur instanceof HttpErrorResponse && erreur.status === 403
              ? MESSAGE_INTERDIT
              : MESSAGE_INDISPONIBLE,
        }),
      ),
    );
  }
}
