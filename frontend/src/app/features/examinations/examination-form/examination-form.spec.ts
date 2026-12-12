import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { ExaminationForm } from './examination-form';

describe('ExaminationForm', () => {
  let component: ExaminationForm;
  let fixture: ComponentFixture<ExaminationForm>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExaminationForm],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ExaminationForm);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
