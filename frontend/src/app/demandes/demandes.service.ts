import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import {
  Categorie,
  CorpsDeMetier,
  DemandeVue,
  Planification,
  SaisieDemande,
  Urgence,
} from './demandes.models';

/** Résultat d'un appel : la demande à jour, ou un message à montrer au gestionnaire. */
export type ResultatDemande = { demande: DemandeVue } | { erreur: string };
/** Conservé pour la saisie (US-11). */
export type ResultatSaisie = ResultatDemande;

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : rien n’a été enregistré, réessayez.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas cette action.';
const MESSAGE_INVALIDE = 'La demande a été refusée : vérifiez les informations saisies.';
const MESSAGE_INTROUVABLE = 'Aucune demande ne porte ce numéro.';

/**
 * Appels à l'API des demandes. Chaque action renvoie la demande à jour, avec ses nouvelles
 * actions possibles : l'écran n'a jamais à deviner ce que le cycle de vie autorise.
 */
@Injectable({ providedIn: 'root' })
export class DemandesService {
  private readonly http = inject(HttpClient);

  /** US-11 : saisie pour le compte d'un locataire, par un gestionnaire. */
  saisirPourLeCompte(saisie: SaisieDemande): Observable<ResultatSaisie> {
    return this.resultat(this.http.post<DemandeVue>('/api/demandes', saisie));
  }

  consulter(numero: string): Observable<ResultatDemande> {
    return this.resultat(this.http.get<DemandeVue>(`/api/demandes/${encodeURIComponent(numero)}`));
  }

  qualifier(numero: string, categorie: Categorie, urgence: Urgence): Observable<ResultatDemande> {
    return this.agir(numero, 'qualification', { categorie, urgence });
  }

  /** US-22 : ajoute une intervention à la fin de la chaîne. */
  ajouterIntervention(numero: string, corpsDeMetier: CorpsDeMetier): Observable<ResultatDemande> {
    return this.agir(numero, 'interventions', { corpsDeMetier });
  }

  /** Planifie l'intervention courante : l'API refuse de planifier la suivante avant la fin de celle-ci. */
  planifier(numero: string, planification: Planification): Observable<ResultatDemande> {
    return this.agir(numero, 'planification', planification);
  }

  demarrerIntervention(numero: string): Observable<ResultatDemande> {
    return this.agir(numero, 'intervention-courante/demarrage');
  }

  terminerIntervention(numero: string): Observable<ResultatDemande> {
    return this.agir(numero, 'intervention-courante/fin');
  }

  signalerAbsence(numero: string): Observable<ResultatDemande> {
    return this.agir(numero, 'intervention-courante/absence');
  }

  cloturer(numero: string): Observable<ResultatDemande> {
    return this.agir(numero, 'cloture');
  }

  private agir(numero: string, action: string, corps: object = {}): Observable<ResultatDemande> {
    return this.resultat(
      this.http.post<DemandeVue>(`/api/demandes/${encodeURIComponent(numero)}/${action}`, corps),
    );
  }

  private resultat(reponse: Observable<DemandeVue>): Observable<ResultatDemande> {
    return reponse.pipe(
      map((demande): ResultatDemande => ({ demande })),
      catchError((erreur: unknown) => of<ResultatDemande>({ erreur: this.messagePour(erreur) })),
    );
  }

  /**
   * Un refus métier garde le message du domaine, rédigé pour être compris :
   * 400 pour une donnée refusée, 409 pour une action impossible dans l'état actuel de la demande.
   * Une panne ne doit jamais passer pour une erreur de saisie.
   */
  private messagePour(erreur: unknown): string {
    if (erreur instanceof HttpErrorResponse) {
      if (erreur.status === 400 || erreur.status === 409) {
        const detail: unknown = erreur.error?.detail;
        return typeof detail === 'string' && detail.length > 0 ? detail : MESSAGE_INVALIDE;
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
