import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PrescriptionService } from '../../../core/services/prescription.service';
import { Prescription } from '../../../shared/models/prescription.model';

@Component({
  selector: 'app-my-prescriptions',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Moje recepty</h1>
          <p class="subtitle">Prehľad predpísaných liekov, dávkovania a platnosti receptov</p>
        </div>
      </div>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      <div class="tabs">
        <button type="button" class="tab" [class.active]="filter() === 'ACTIVE'" (click)="filter.set('ACTIVE')">
          Aktívne recepty
        </button>
        <button type="button" class="tab" [class.active]="filter() === 'ALL'" (click)="filter.set('ALL')">
          Všetky recepty ({{ prescriptions().length }})
        </button>
      </div>

      <section class="card">
        @if (loading()) {
          <p class="empty-state">Načítavam vaše recepty...</p>
        } @else {
          <div class="table-wrapper">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Recept</th>
                  <th>Dátum predpisu</th>
                  <th>Platný do</th>
                  <th>Predpísané lieky a dávkovanie</th>
                  <th>Stav</th>
                </tr>
              </thead>
              <tbody>
                @for (p of filteredPrescriptions(); track p.id) {
                  <tr>
                    <td><strong>#{{ p.id }}</strong></td>
                    <td>{{ p.issuedAt | date:'dd.MM.yyyy' }}</td>
                    <td>
                      <span [class.expired]="isExpired(p)">
                        {{ p.validUntil | date:'dd.MM.yyyy' }}
                      </span>
                    </td>
                    <td>
                      @for (it of p.items; track it.medication.id) {
                        <div class="med-item">
                          <div>
                            <strong>{{ it.medication.name }}</strong>
                            @if (it.medication.supplement) { <span> — {{ it.medication.supplement }}</span> }
                          </div>
                          <div class="dosage-line">
                            Dávkovanie: <strong>{{ it.dosage }}</strong> • Počet balení: <strong>{{ it.packageCount }} ks</strong>
                          </div>
                          @if (it.instructions) {
                            <div class="instructions">Pokyny: {{ it.instructions }}</div>
                          }
                        </div>
                      }
                      @if (p.note) {
                        <div class="note">Poznámka lekára: {{ p.note }}</div>
                      }
                    </td>
                    <td>
                      @if (p.status === 'DISPENSED') {
                        <span class="status-badge status-dispensed">Vydaný v lekárni</span>
                      } @else if (isExpired(p)) {
                        <span class="status-badge status-expired">Exspirovaný</span>
                      } @else {
                        <span class="status-badge status-active">Pripravený na výdaj</span>
                      }
                    </td>
                  </tr>
                } @empty {
                  <tr>
                    <td colspan="5" class="empty-state">
                      {{ filter() === 'ACTIVE' ? 'Momentálne nemáte žiadne aktívne recepty.' : 'Zatiaľ vám neboli predpísané žiadne lieky.' }}
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    </div>
  `,
  styles: [`
    .page-container { padding: 24px 32px; max-width: 1100px; }
    .page-header { margin-bottom: 20px; }
    .page-header h1 { margin: 0; font-size: 28px; font-weight: 600; color: #1E293B; }
    .subtitle { margin: 4px 0 0; font-size: 14px; color: #64748B; }
    .tabs { display: flex; gap: 8px; margin-bottom: 16px; }
    .tab { background: #FFFFFF; border: 1px solid #E2E8F0; color: #64748B; padding: 9px 16px; border-radius: 6px; font-size: 14px; font-weight: 500; cursor: pointer; }
    .tab.active { background: #2563EB; border-color: #2563EB; color: #FFFFFF; }
    .card { background: #FFFFFF; border: 1px solid #E2E8F0; border-radius: 8px; padding: 24px; }
    .table-wrapper { overflow-x: auto; }
    .data-table { width: 100%; border-collapse: collapse; font-size: 14px; }
    .data-table th, .data-table td { text-align: left; padding: 12px; border-bottom: 1px solid #E2E8F0; vertical-align: top; }
    .data-table th { background: #F8FAFC; color: #64748B; font-weight: 600; font-size: 12px; text-transform: uppercase; }
    .med-item { margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px dashed #E2E8F0; }
    .med-item:last-child { margin-bottom: 0; padding-bottom: 0; border-bottom: none; }
    .dosage-line { font-size: 13px; color: #2563EB; margin-top: 2px; }
    .instructions, .note { font-size: 13px; color: #64748B; margin-top: 2px; }
    .expired { color: #DC2626; font-weight: 600; }
    .status-badge { display: inline-block; font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 999px; white-space: nowrap; }
    .status-active { background: #DBEAFE; color: #1E40AF; }
    .status-dispensed { background: #DCFCE7; color: #16A34A; }
    .status-expired { background: #FEE2E2; color: #DC2626; }
    .alert-error { background: #FEE2E2; color: #DC2626; padding: 12px 16px; border-radius: 8px; margin-bottom: 16px; font-size: 14px; }
    .empty-state { text-align: center; color: #64748B; padding: 24px; }
  `]
})
export class MyPrescriptions implements OnInit {
  private readonly prescriptionService = inject(PrescriptionService);

  prescriptions = signal<Prescription[]>([]);
  filter = signal<'ACTIVE' | 'ALL'>('ACTIVE');
  loading = signal(true);
  errorMessage = signal<string | null>(null);

  filteredPrescriptions = computed(() => {
    if (this.filter() === 'ALL') return this.prescriptions();
    return this.prescriptions().filter(p => p.status === 'ACTIVE' && !this.isExpired(p));
  });

  ngOnInit(): void {
    this.prescriptionService.getMyPrescriptions().subscribe({
      next: list => {
        this.prescriptions.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('Nepodarilo sa načítať vaše recepty.');
        this.loading.set(false);
      }
    });
  }

  isExpired(p: Prescription): boolean {
    const today = new Date().toISOString().slice(0, 10);
    return p.status === 'ACTIVE' && p.validUntil < today;
  }
}
