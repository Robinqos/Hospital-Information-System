import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { NAVIGATION_ITEMS } from '../../../core/config/navigation.config';
import { finalize } from 'rxjs';

@Component({
  selector: 'app-sidebar',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss'
})
export class Sidebar {

  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly navigationItems = computed(() => {
    const role = this.authService.role();

    if (!role) {
      return [];
    }

    return NAVIGATION_ITEMS.filter(
      item => item.roles.includes(role)
    );
  });

  logout(): void {
    this.authService.logoutRequest()
      .pipe(
        finalize(() => {
          this.authService.logout();
          this.router.navigate(['/login']);
        })
      )
      .subscribe({
        error: () => {
          console.warn('Logout audit request failed');
        }
      });
  }
}
