import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { libelleRole } from './core/auth/auth.models';
import { AuthService } from './core/auth/auth.service';
import { NAVIGATION, aLeRole } from './core/auth/autorisations';

/**
 * Structure commune à toutes les pages d'Illico : lien d'évitement, en-tête avec le compte connecté,
 * navigation limitée aux pages du rôle (US-02) et zone de contenu principal.
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly nomApplication = 'Illico';

  protected readonly role = computed(() => libelleRole(this.auth.profil()?.role ?? ''));

  /** US-02 : l'interface masque les fonctions que le rôle ne peut pas utiliser. */
  protected readonly navigation = computed(() =>
    NAVIGATION.filter((entree) => aLeRole(this.auth.profil()?.role, entree.roles)),
  );

  /** Deux lettres tirées de l'identifiant : « claire.dubois@… » donne « CD ». */
  protected readonly initiales = computed(() => {
    const nom = (this.auth.profil()?.identifiant ?? '').split('@')[0];
    return nom
      .split(/[.\-_]/)
      .filter((partie) => partie.length > 0)
      .slice(0, 2)
      .map((partie) => partie[0].toUpperCase())
      .join('');
  });

  protected seDeconnecter(): void {
    this.auth.deconnexion().subscribe(() => {
      void this.router.navigateByUrl('/');
    });
  }
}
