import { Component, computed, inject } from '@angular/core';

import { AuthService } from '../../core/services/auth.service';
import { ROLE_LABELS } from '../../core/config/role.config';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard {

  private readonly authService = inject(AuthService);

  readonly username = this.authService.username;

  readonly roleLabel = computed(() => {
    const role = this.authService.role();

    return role ? ROLE_LABELS[role] : '';
  });
}
