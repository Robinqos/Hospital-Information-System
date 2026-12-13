import { DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin, map } from 'rxjs';
import { API_URL } from '../../core/config/api.config';
import { AuthService } from '../../core/services/auth.service';
import { PatientService } from '../../core/services/patient.service';
import { PatientSummary } from '../../shared/models/patient.model';

interface Doctor {
  id: number;
  name: string;
  clinicId: number;
  clinicName: string;
}

interface Appointment {
  id: number;
  patientId: number;
  doctorId: number;
  patientName: string;
  doctorName: string;
  clinicName: string;
  startsAt: string;
  endsAt: string;
  cancelled: boolean;
}

@Component({
  selector: 'app-appointments',
  imports: [DatePipe, FormsModule],
  templateUrl: './appointments.html',
  styleUrl: './appointments.scss'
})
export class Appointments implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly patients = inject(PatientService);
  private readonly url = API_URL + '/appointments';
  private diaryRequest = 0;
  private searchRequest = 0;

  readonly role = this.auth.role;
  readonly canManage = this.role() === 'NURSE' || this.role() === 'RECEPTIONIST';
  readonly entries = signal<Appointment[]>([]);
  readonly doctors = signal<Doctor[]>([]);
  readonly results = signal<PatientSummary[]>([]);
  readonly selectedPatient = signal<{ id: number; name: string } | null>(null);
  readonly diaryError = signal('');
  readonly formError = signal('');
  readonly searchMessage = signal('');
  readonly doctorError = signal('');
  readonly loading = signal(false);
  readonly saving = signal(false);

  day = this.localDateTime(new Date()).slice(0, 10);
  doctorFilter = 0;
  doctorId = 0;
  startsAt = '';
  endsAt = '';
  search = '';
  editingId: number | null = null;
  formOpen = false;

  ngOnInit(): void {
    this.loadDiary();
    if (this.canManage) {
      this.http.get<Doctor[]>(this.url + '/doctors').subscribe({
        next: doctors => this.doctors.set(doctors),
        error: () => this.doctorError.set('Lekárov sa nepodarilo načítať.')
      });
    }
  }

  loadDiary(): void {
    const request = ++this.diaryRequest;
    this.entries.set([]);
    this.diaryError.set('');
    if (!this.day) {
      this.loading.set(false);
      return;
    }
    const from = new Date(this.day + 'T00:00');
    const to = new Date(from);
    to.setDate(to.getDate() + 1);
    const url = this.role() === 'PATIENT' ? API_URL + '/me/appointments' : this.url;
    this.loading.set(true);
    this.http.get<Appointment[]>(url, {
      params: { from: from.toISOString(), to: to.toISOString() }
    }).subscribe({
      next: entries => {
        if (request === this.diaryRequest) {
          this.entries.set(entries);
          this.loading.set(false);
        }
      },
      error: () => {
        if (request === this.diaryRequest) {
          this.diaryError.set('Termíny sa nepodarilo načítať.');
          this.loading.set(false);
        }
      }
    });
  }

  readonly filterByDoctor = (item: Appointment): boolean => !this.doctorFilter || item.doctorId === this.doctorFilter;

  changeDay(days: number): void {
    const date = new Date(this.day + 'T12:00');
    date.setDate(date.getDate() + days);
    this.day = this.localDateTime(date).slice(0, 10);
    this.loadDiary();
  }

  findPatients(): void {
    const request = ++this.searchRequest;
    this.results.set([]);
    this.searchMessage.set('');
    const search = this.search.trim();
    if (!search) {
      return;
    }
    const lookup = (query: string) => this.patients.getPatients({ search: query, page: 0, size: 10 });
    const personalNumber = /^([0-9]{6})\/?([0-9]{3,4})$/.exec(search);
    const matches = personalNumber
      ? forkJoin([lookup(personalNumber[1] + '/' + personalNumber[2]),
          lookup(personalNumber[1] + personalNumber[2])]).pipe(
          map(pages => pages.flatMap(page => page.content).filter(patient =>
            patient.personalNumber?.replace('/', '') === personalNumber[1] + personalNumber[2]
          ))
        )
      : lookup(search).pipe(map(page => page.content));

    matches.subscribe({
      next: patients => {
        if (request === this.searchRequest) {
          this.results.set(patients);
          this.searchMessage.set(patients.length ? '' : 'Nenašli sa žiadni pacienti.');
        }
      },
      error: () => {
        if (request === this.searchRequest) {
          this.searchMessage.set('Pacientov sa nepodarilo načítať.');
        }
      }
    });
  }

  openForm(appointment?: Appointment): void {
    this.editingId = appointment?.id ?? null;
    this.doctorId = appointment?.doctorId ?? this.doctorFilter;
    this.startsAt = appointment ? this.localDateTime(new Date(appointment.startsAt)) : this.day + 'T09:00';
    this.endsAt = appointment ? this.localDateTime(new Date(appointment.endsAt)) : this.day + 'T09:30';
    this.search = '';
    this.results.set([]);
    this.searchRequest++;
    this.searchMessage.set('');
    this.formError.set('');
    this.selectedPatient.set(appointment ? { id: appointment.patientId, name: appointment.patientName } : null);
    this.formOpen = true;
  }

  save(): void {
    const patient = this.selectedPatient();
    const startsAt = new Date(this.startsAt);
    const endsAt = new Date(this.endsAt);
    if (!patient || !this.doctorId || !(startsAt < endsAt)) {
      this.formError.set('Vyberte pacienta a lekára. Koniec musí byť po začiatku.');
      return;
    }
    const booking = {
      patientId: patient.id,
      doctorId: this.doctorId,
      startsAt: startsAt.toISOString(),
      endsAt: endsAt.toISOString()
    };
    this.formError.set('');
    this.saving.set(true);
    const request = this.editingId === null
      ? this.http.post<void>(this.url, booking)
      : this.http.put<void>(this.url + '/' + this.editingId, booking);
    request.subscribe({
      next: () => {
        this.formOpen = false;
        this.saving.set(false);
        this.day = this.startsAt.slice(0, 10);
        this.loadDiary();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.formError.set(error.status === 409
          ? 'Lekár už má termín v tomto čase alebo bol termín medzičasom zrušený.'
          : 'Termín sa nepodarilo uložiť.');
      }
    });
  }

  cancel(appointment: Appointment): void {
    if (!window.confirm('Zrušiť termín pacienta ' + appointment.patientName + '?')) {
      return;
    }
    this.saving.set(true);
    this.http.post<void>(this.url + '/' + appointment.id + '/cancel', null).subscribe({
      next: () => {
        this.saving.set(false);
        this.loadDiary();
      },
      error: () => {
        this.saving.set(false);
        this.diaryError.set('Termín sa nepodarilo zrušiť.');
      }
    });
  }

  private localDateTime(date: Date): string {
    return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
  }
}
