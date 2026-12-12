import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { PatientDetail } from './patient-detail';

describe('PatientDetail', () => {
  let component: PatientDetail;
  let fixture: ComponentFixture<PatientDetail>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PatientDetail],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(PatientDetail);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
