import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { Intervenant, SaisieIntervenant } from './prestataires.models';

export type ResultatIntervenant = { intervenant: Intervenant } | { erreur: string };
export type ResultatIntervenants = { intervenants: Intervenant[] } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : rien n’a été enregistré, réessayez.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas de gérer les prestataires.';
const MESSAGE_INTROUVABLE = 'Cet intervenant n’existe pas.';

/** Appels à l'API des intervenants : la régie et les entreprises prestataires. */
@Injectable({ providedIn: 'root' })
export class PrestatairesService {
  private readonly http = inject(HttpClient);

  lister(): Observable<ResultatIntervenants> {
    return this.http.get<Intervenant[]>('/api/intervenants').pipe(
      map((intervenants): ResultatIntervenants => ({ intervenants })),
      catchError((erreur: unknown) =>
        of<ResultatIntervenants>({ erreur: this.messagePour(erreur) }),
      ),
    );
  }

  consulter(id: string): Observable<ResultatIntervenant> {
    return this.resultat(this.http.get<Intervenant>(`/api/intervenants/${encodeURIComponent(id)}`));
  }

  enregistrer(saisie: SaisieIntervenant): Observable<ResultatIntervenant> {
    return this.resultat(this.http.post<Intervenant>('/api/intervenants', saisie));
  }

  modifier(id: string, saisie: SaisieIntervenant): Observable<ResultatIntervenant> {
    return this.resultat(
      this.http.put<Intervenant>(`/api/intervenants/${encodeURIComponent(id)}`, saisie),
    );
  }

  ajouterTechnicien(id: string, technicien: { nom: string; prenom: string; identifiant: string }) {
    return this.resultat(
      this.http.post<Intervenant>(
        `/api/intervenants/${encodeURIComponent(id)}/techniciens`,
        technicien,
      ),
    );
  }

  desactiver(id: string): Observable<ResultatIntervenant> {
    return this.resultat(
      this.http.post<Intervenant>(`/api/intervenants/${encodeURIComponent(id)}/desactivation`, {}),
    );
  }

  private resultat(reponse: Observable<Intervenant>): Observable<ResultatIntervenant> {
    return reponse.pipe(
      map((intervenant): ResultatIntervenant => ({ intervenant })),
      catchError((erreur: unknown) =>
        of<ResultatIntervenant>({ erreur: this.messagePour(erreur) }),
      ),
    );
  }

  /** Un refus métier (400, 409) garde le message du domaine, rédigé pour l'administrateur. */
  private messagePour(erreur: unknown): string {
    if (erreur instanceof HttpErrorResponse) {
      if (erreur.status === 400 || erreur.status === 409) {
        const detail: unknown = erreur.error?.detail;
        return typeof detail === 'string' && detail.length > 0
          ? detail
          : 'Vérifiez les informations saisies.';
      }
      if (erreur.status === 403) {
        return MESSAGE_INTERDIT;
      }
      if (erreur.status === 404) {
        return MESSAGE_INTROUVABLE;
      }
    }
    return MESSAGE_INDISPONIBLE;
  }
}
