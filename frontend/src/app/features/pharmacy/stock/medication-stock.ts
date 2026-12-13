import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, debounceTime, distinctUntilChanged, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PrescriptionService } from '../../../core/services/prescription.service';
import { Medication } from '../../../shared/models/prescription.model';

@Component({
  selector: 'app-medication-stock',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './medication-stock.html',
  styleUrl: './medication-stock.scss'
})
export class MedicationStock implements OnInit {
  private readonly prescriptionService = inject(PrescriptionService);
  private readonly search$ = new Subject<string>();

  medications = signal<Medication[]>([]);
  searchQuery = signal('');
  inStockOnly = signal(true);
  loading = signal(false);
  message = signal<string | null>(null);

  constructor() {
    this.search$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      switchMap(q => {
        this.loading.set(true);
        return this.prescriptionService.searchMedications(q, 0, 50, this.inStockOnly());
      }),
      takeUntilDestroyed()
    ).subscribe({
      next: res => {
        this.medications.set(res.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  ngOnInit(): void {
    this.reload();
  }

  onSearch(query: string): void {
    this.searchQuery.set(query);
    if (query.trim().length >= 2) {
      this.inStockOnly.set(false); // pri hľadaní zobrazí aj lieky s 0 ks, aby sa dali naskladniť
    }
    this.search$.next(query);
  }

  toggleInStockOnly(checked: boolean): void {
    this.inStockOnly.set(checked);
    this.reload();
  }

  addStock(med: Medication, amount: number): void {
    this.prescriptionService.adjustStock(med.id, amount).subscribe({
      next: updated => {
        this.medications.update(list => list.map(m => m.id === updated.id ? updated : m));
        const actionText = amount > 0
          ? `Naskladnené +${amount} ks`
          : `Odobraté ${Math.abs(amount)} ks`;
        this.message.set(`${actionText} pre liek ${updated.name} (spolu: ${updated.stockQuantity} ks).`);
      }
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.prescriptionService.searchMedications(this.searchQuery(), 0, 50, this.inStockOnly()).subscribe({
      next: res => {
        this.medications.set(res.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}
