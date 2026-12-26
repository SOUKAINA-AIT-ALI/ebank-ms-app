import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

interface CreditRequest {
  reference: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  submittedAt: string;
  decisionReason?: string;
}

interface CreditNotification {
  eventId: string;
  creditReference: string;
  status: string;
  message: string;
  createdAt: string;
}

const CREDIT_API = 'http://localhost:9999/CREDIT-SERVICE/credit-requests';
const NOTIFICATION_API = 'http://localhost:9999/NOTIFICATION-SERVICE/notifications/mine';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './credits.html',
  styleUrl: './credits.css',
})
export class Credits {
  private readonly http = inject(HttpClient);
  readonly requests = signal<CreditRequest[]>([]);
  readonly notifications = signal<CreditNotification[]>([]);
  readonly amount = signal<number | null>(null);
  readonly durationMonths = signal<number | null>(null);
  readonly linkCode = signal('');
  readonly message = signal('');
  readonly error = signal('');

  constructor() {
    this.refresh();
  }

  refresh(): void {
    this.http.get<CreditRequest[]>(`${CREDIT_API}/mine`).subscribe({
      next: (items) => this.requests.set(items),
      error: () => this.error.set('Impossible de charger vos demandes. Vérifiez que credit-service fonctionne.'),
    });
    this.http.get<CreditNotification[]>(NOTIFICATION_API).subscribe({
      next: (items) => this.notifications.set(items),
      error: () => undefined,
    });
  }

  submit(): void {
    this.message.set('');
    this.error.set('');
    this.http.post<CreditRequest>(CREDIT_API, {
      amount: this.amount(),
      durationMonths: this.durationMonths(),
    }).subscribe({
      next: (request) => {
        this.message.set(`Demande enregistrée. Référence : ${request.reference}`);
        this.amount.set(null);
        this.durationMonths.set(null);
        this.refresh();
      },
      error: (response) => this.error.set(response.error?.detail ?? 'La demande n’a pas pu être enregistrée.'),
    });
  }

  createLinkCode(): void {
    this.http.post<{ code: string; expiresAt: string }>(`${CREDIT_API}/telegram/link-codes`, {}).subscribe({
      next: ({ code, expiresAt }) => {
        this.linkCode.set(code);
        this.message.set(`Envoyez /link ${code} au bot Telegram avant ${new Date(expiresAt).toLocaleTimeString()}.`);
      },
      error: () => this.error.set('Impossible de créer le code. Vérifiez votre connexion et votre rôle CLIENT.'),
    });
  }

  countStatus(status: CreditRequest['status']): number {
    return this.requests().filter((request) => request.status === status).length;
  }

  statusLabel(status: CreditRequest['status']): string {
    return ({ PENDING: 'En attente', APPROVED: 'Acceptée', REJECTED: 'Refusée' })[status];
  }
}
