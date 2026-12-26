import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Credits } from './credits';

describe('Credits', () => {
  const creditApi = 'http://localhost:9999/CREDIT-SERVICE/credit-requests';
  const notificationApi = 'http://localhost:9999/NOTIFICATION-SERVICE/notifications/mine';
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Credits],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the client requests and notifications', () => {
    const fixture = TestBed.createComponent(Credits);
    fixture.detectChanges();

    http.expectOne(`${creditApi}/mine`).flush([]);
    http.expectOne(notificationApi).flush([]);
    expect(fixture.componentInstance.requests()).toEqual([]);
    expect(fixture.componentInstance.notifications()).toEqual([]);
  });

  it('submits an Angular request and reloads the client history', () => {
    const component = TestBed.createComponent(Credits).componentInstance;
    http.expectOne(`${creditApi}/mine`).flush([]);
    http.expectOne(notificationApi).flush([]);
    component.amount.set(25000);
    component.durationMonths.set(24);

    component.submit();

    const submission = http.expectOne(creditApi);
    expect(submission.request.method).toBe('POST');
    expect(submission.request.body).toEqual({ amount: 25000, durationMonths: 24 });
    submission.flush({ reference: 'CR-TEST', amount: 25000, durationMonths: 24, channel: 'ANGULAR', status: 'PENDING', submittedAt: '2026-12-01T10:00:00Z' });
    http.expectOne(`${creditApi}/mine`).flush([]);
    http.expectOne(notificationApi).flush([]);
    expect(component.message()).toContain('CR-TEST');
  });
});
