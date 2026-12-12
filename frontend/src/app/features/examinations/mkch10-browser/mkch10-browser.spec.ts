import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';

import { Mkch10Browser } from './mkch10-browser';

describe('Mkch10Browser', () => {
  let component: Mkch10Browser;
  let fixture: ComponentFixture<Mkch10Browser>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Mkch10Browser],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Mkch10Browser);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
