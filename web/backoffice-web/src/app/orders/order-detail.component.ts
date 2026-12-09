import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin } from 'rxjs';
import { OrderApiService } from './order-api.service';
import { EXPECTED_REPLIES, Order, SagaReplyType, STATUS_LABELS } from './order.model';

@Component({
  selector: 'app-order-detail',
  standalone: true,
  imports: [FormsModule],
  template: `
    <h1>Suivi d'une commande</h1>
    <form (ngSubmit)="load()" class="search">
      <label for="order-id">Identifiant</label>
      <input id="order-id" name="orderId" [(ngModel)]="orderId" required />
      <button type="submit">Rechercher</button>
    </form>

    @if (error()) {
      <p role="alert" class="error">{{ error() }}</p>
    }

    @if (order(); as o) {
      <section class="card">
        <h2>{{ labels[o.status] }}</h2>
        <dl>
          <dt>Client</dt><dd>{{ o.customerId }}</dd>
          <dt>Offre</dt><dd>{{ o.offerCode }}</dd>
          <dt>Adresse</dt><dd>{{ o.postalCode }} {{ o.city }}</dd>
          <dt>Ligne</dt><dd>{{ o.lineId ?? '—' }}</dd>
          <dt>Facture</dt><dd>{{ o.invoiceId ?? '—' }}</dd>
          @if (o.failureReason) { <dt>Motif</dt><dd class="error">{{ o.failureReason }}</dd> }
        </dl>

        <h3>Historique de la saga</h3>
        <ol class="history">
          @for (s of o.history; track $index) { <li>{{ labels[s] }}</li> }
        </ol>

        <h3>Commandes émises</h3>
        <ul class="commands">
          @for (c of commands(); track $index) { <li>{{ c }}</li> } @empty { <li>Aucune</li> }
        </ul>

        @if (o.status === 'PENDING_ELIGIBILITY') {
          <button type="button" class="danger" (click)="cancel()">Annuler la commande</button>
        }

        @if (expectedReplies().length) {
          <h3>Forcer une réponse de participant</h3>
          <p class="hint">À utiliser si un participant ne répond plus (incident) : l'action est tracée.</p>
          <div class="replies">
            @for (r of expectedReplies(); track r) {
              <button type="button" (click)="reply(r)">{{ r }}</button>
            }
          </div>
        }
      </section>
    }
  `,
  styles: [`
    .search { display: flex; gap: .5rem; align-items: center; margin-bottom: 1rem; }
    .card { background: #fff; border-radius: 10px; padding: 1.25rem; }
    dl { display: grid; grid-template-columns: max-content 1fr; gap: .25rem 1rem; }
    .error { color: #b42318; }
    .replies { display: flex; flex-wrap: wrap; gap: .5rem; }
    .danger { background: #b42318; color: #fff; }
    .hint { color: #555; font-size: .9rem; }
  `],
})
export class OrderDetailComponent {
  private readonly api = inject(OrderApiService);

  readonly labels = STATUS_LABELS;
  orderId = '';
  readonly order = signal<Order | null>(null);
  readonly commands = signal<string[]>([]);
  readonly error = signal<string | null>(null);

  expectedReplies(): SagaReplyType[] {
    const o = this.order();
    return o ? EXPECTED_REPLIES[o.status] ?? [] : [];
  }

  load(): void {
    const id = this.orderId.trim();
    this.error.set(null);
    forkJoin({ order: this.api.get(id), commands: this.api.sagaCommands(id) }).subscribe({
      next: ({ order, commands }) => {
        this.order.set(order);
        this.commands.set(commands);
      },
      error: (e: HttpErrorResponse) => {
        this.order.set(null);
        this.error.set(e.status === 404 ? 'Commande introuvable.' : `Erreur ${e.status} : service indisponible.`);
      },
    });
  }

  cancel(): void {
    const o = this.order();
    if (!o) return;
    this.api.cancel(o.id).subscribe({
      next: (updated) => this.order.set(updated),
      error: (e: HttpErrorResponse) => this.error.set(e.error?.detail ?? 'Annulation impossible.'),
    });
  }

  reply(type: SagaReplyType): void {
    const o = this.order();
    if (!o) return;
    const details = type === 'LINE_PROVISIONED' ? { lineId: `LINE-MANUEL-${Date.now()}` }
      : type === 'CUSTOMER_BILLED' ? { invoiceId: `INV-MANUEL-${Date.now()}` }
      : type.endsWith('REFUSED') || type.endsWith('FAILED') ? { reason: 'Forcé par le back-office' }
      : {};
    this.api.reply(o.id, type, details).subscribe({
      next: ({ order }) => {
        this.order.set(order);
        this.api.sagaCommands(order.id).subscribe((c) => this.commands.set(c));
      },
      error: (e: HttpErrorResponse) => this.error.set(e.error?.detail ?? 'Réponse refusée.'),
    });
  }
}
