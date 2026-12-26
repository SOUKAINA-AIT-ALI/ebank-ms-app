import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Advisor } from './advisor';

describe('Advisor', () => {
  const advisorApi = 'http://localhost:9999/CREDIT-SERVICE/credit-requests/advisor';
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Advisor],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('requires a reason before rejecting a request', () => {
    const component = TestBed.createComponent(Advisor).componentInstance;
    http.expectOne(advisorApi).flush([]);
    http.expectOne(`${advisorApi}/dashboard`).flush({ pendingCount: 0, approvedCount: 0, rejectedCount: 0, averageDecisionHours: 0, processedCount: 0 });

    component.decide({ reference: 'CR-TEST', ownerSubject: 'client-1', amount: 5000, durationMonths: 12,
      channel: 'TELEGRAM', status: 'PENDING', submittedAt: '2026-12-01T10:00:00Z' }, 'REJECTED');

    expect(component.error()).toContain('motif est obligatoire');
    http.expectNone(`${advisorApi}/CR-TEST/decision`);
  });
});
