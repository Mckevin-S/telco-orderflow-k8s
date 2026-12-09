import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Order, SagaReplyType } from './order.model';

@Injectable({ providedIn: 'root' })
export class OrderApiService {
  private readonly http = inject(HttpClient);

  get(id: string): Observable<Order> {
    return this.http.get<Order>(`/api/orders/${encodeURIComponent(id)}`);
  }

  sagaCommands(id: string): Observable<string[]> {
    return this.http.get<string[]>(`/api/orders/${encodeURIComponent(id)}/saga-commands`);
  }

  cancel(id: string): Observable<Order> {
    return this.http.post<Order>(`/api/orders/${encodeURIComponent(id)}/cancel`, {});
  }

  reply(id: string, type: SagaReplyType, details: { lineId?: string; invoiceId?: string; reason?: string } = {}):
    Observable<{ outcome: string; order: Order }> {
    return this.http.post<{ outcome: string; order: Order }>(
      `/api/orders/${encodeURIComponent(id)}/saga-replies`, { type, ...details });
  }
}
