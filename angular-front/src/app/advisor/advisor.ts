import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

interface CreditRequest {
  reference: string;
  ownerSubject: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  submittedAt: string;
  decisionReason?: string;
}

interface Dashboard {
  pendingCount: number;
  approvedCount: number;
  rejectedCount: number;
  averageDecisionHours: number;
  processed: number;
}

const API = 'http://localhost:9999/CREDIT-SERVICE/credit-requests/advisor';

@Component({
  selector: 'app-advisor',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './advisor.html',
  styleUrl: './advisor.css',
})
export class Advisor {
  private readonly http = inject(HttpClient);
  readonly requests = signal<CreditRequest[]>([]);
  readonly dashboard = signal<Dashboard | null>(null);
  readonly from = signal('');
  readonly to = signal('');
  readonly reasons = signal<Record<string, string>>({});
  readonly error = signal('');
  readonly message = signal('');

  constructor() { this.load(); }

  setReason(reference: string, reason: string): void {
    this.reasons.update((values) => ({ ...values, [reference]: reason }));
  }

  load(): void {
    let params = new HttpParams();
    if (this.from()) params = params.set('from', this.from());
    if (this.to()) params = params.set('to', this.to());
    this.http.get<CreditRequest[]>(API, { params }).subscribe({
      next: (items) => this.requests.set(items),
      error: () => this.error.set('Impossible de charger les demandes conseiller.'),
    });
    this.http.get<Dashboard>(`${API}/dashboard`, { params }).subscribe({
      next: (summary) => this.dashboard.set(summary),
      error: () => this.error.set('Impossible de charger le tableau de bord.'),
    });
  }

  decide(request: CreditRequest, status: 'APPROVED' | 'REJECTED'): void {
    const reason = this.reasons()[request.reference]?.trim() ?? '';
    if (status === 'REJECTED' && !reason) {
      this.error.set('Un motif est obligatoire pour refuser une demande.');
      return;
    }
    this.error.set('');
    this.message.set('');
    this.http.post<CreditRequest>(`${API}/${request.reference}/decision`, { status, reason }).subscribe({
      next: () => {
        this.message.set(`Décision enregistrée pour ${request.reference}.`);
        this.load();
      },
      error: (response) => this.error.set(response.error?.detail ?? 'La décision n’a pas pu être enregistrée.'),
    });
  }

  statusLabel(status: CreditRequest['status']): string {
    return ({ PENDING: 'En attente', APPROVED: 'Acceptée', REJECTED: 'Refusée' })[status];
  }
}
