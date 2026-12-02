import {
  Component,
  computed,
  inject,
  OnInit,
  signal
} from '@angular/core';

import { AuthService } from '../../../core/services/auth.service';
import { ROLE_LABELS } from '../../../core/config/role.config';
import { UserResponse } from '../../models/auth.model';

@Component({
  selector: 'app-header',
  templateUrl: './header.html',
  styleUrl: './header.scss'
})
export class Header implements OnInit {

  private readonly authService = inject(AuthService);

  readonly user = signal<UserResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal(false);

  readonly fullName = computed(() => {
    const user = this.user();

    if (!user) {
      return '';
    }

    return `${user.firstName} ${user.lastName}`;
  });

  readonly initials = computed(() => {
    const user = this.user();

    if (!user) {
      return '';
    }

    return (
      user.firstName.charAt(0) +
      user.lastName.charAt(0)
    ).toUpperCase();
  });

  readonly roleLabel = computed(() => {
    const user = this.user();

    if (!user) {
      return '';
    }

    return ROLE_LABELS[user.role] ?? user.role;
  });

  ngOnInit(): void {
    this.authService.getCurrentUser().subscribe({
      next: user => {
        this.user.set(user);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(true);
        this.loading.set(false);
      }
    });
  }
}
