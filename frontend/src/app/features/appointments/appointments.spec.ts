import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { API_URL } from '../../core/config/api.config';
import { AuthService } from '../../core/services/auth.service';
import { Appointments } from './appointments';

describe('Appointments patient search', () => {
  let fixture: ComponentFixture<Appointments>;
  let component: Appointments;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Appointments],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { role: () => 'RECEPTIONIST' } }
      ]
    });
    fixture = TestBed.createComponent(Appointments);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function lookup(search: string) {
    return http.expectOne(request =>
      request.url === API_URL + '/patients' && request.params.get('search') === search
    );
  }

  it.each(['8554120001', '855412/0001'])('finds an exact personal number for input %s', input => {
    component.search = input;
    component.findPatients();

    lookup('855412/0001').flush({ content: [{ id: 1, personalNumber: '855412/0001' }] });
    lookup('8554120001').flush({
      content: [{ id: 2, personalNumber: '8554120001' }, { id: 3, personalNumber: null }]
    });

    expect(component.results().map(patient => patient.id)).toEqual([1, 2]);
  });

  it.each(['Anna', '8554'])('shows stored personal numbers in the results for %s', search => {
    fixture.detectChanges();
    http.expectOne(request => request.url === API_URL + '/appointments').flush([]);
    http.expectOne(API_URL + '/appointments/doctors').flush([]);
    component.openForm();
    component.search = search;
    component.findPatients();
    lookup(search).flush({
      content: [
        { id: 1, firstName: 'Anna', lastName: 'Bieliková', birthDate: '1985-04-12', personalNumber: '855412/0001' },
        { id: 2, firstName: 'Anna', lastName: 'Testová', personalNumber: null }
      ]
    });
    fixture.detectChanges();

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('form button') as NodeListOf<HTMLButtonElement>);
    expect(buttons.find(button => button.textContent.includes('Bieliková'))?.textContent)
      .toContain('Rodné číslo: 855412/0001');
    expect(buttons.find(button => button.textContent.includes('Testová'))?.textContent)
      .not.toContain('Rodné číslo');
  });
});
