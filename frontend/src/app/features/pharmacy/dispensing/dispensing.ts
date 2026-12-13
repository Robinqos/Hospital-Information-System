import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { PrescriptionService } from '../../../core/services/prescription.service';
import { Prescription } from '../../../shared/models/prescription.model';

@Component({
  selector: 'app-dispensing',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dispensing.html',
  styleUrl: './dispensing.scss'
})
export class Dispensing implements OnInit {
  private readonly prescriptionService = inject(PrescriptionService);

  prescriptions = signal<Prescription[]>([]);
  filterStatus = signal<'ALL' | 'ACTIVE' | 'DISPENSED'>('ACTIVE');
  loading = signal(true);
  processingId = signal<number | null>(null);
  errorMessage = signal<string | null>(null);
  successMessage = signal<string | null>(null);

  filteredPrescriptions = computed(() => {
    const status = this.filterStatus();
    if (status === 'ALL') return this.prescriptions();
    return this.prescriptions().filter(p => p.status === status);
  });

  ngOnInit(): void {
    this.loadPrescriptions();
  }

  loadPrescriptions(): void {
    this.loading.set(true);
    this.prescriptionService.getRecentPrescriptions().subscribe({
      next: list => {
        this.prescriptions.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('Nepodarilo sa načítať recepty na výdaj.');
        this.loading.set(false);
      }
    });
  }

  canDispense(p: Prescription): boolean {
    if (p.status !== 'ACTIVE') return false;
    return p.items.every(it => (it.medication.stockQuantity ?? 0) >= it.packageCount);
  }

  dispense(p: Prescription): void {
    this.processingId.set(p.id);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.prescriptionService.dispensePrescription(p.id).subscribe({
      next: updated => {
        this.prescriptions.update(list => list.map(item => item.id === updated.id ? updated : item));
        this.processingId.set(null);
        this.successMessage.set(`Recept #${p.id} bol úspešne vydaný a zásoby na sklade boli odpočítané.`);
      },
      error: err => {
        this.processingId.set(null);
        this.errorMessage.set(err?.error?.message || 'Recept sa nepodarilo vydať. Skontrolujte stav skladu a platnosť.');
      }
    });
  }
}
