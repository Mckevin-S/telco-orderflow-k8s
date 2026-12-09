import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { OrderDetailComponent } from './order-detail.component';
import { Order } from './order.model';

const order = (patch: Partial<Order> = {}): Order => ({
  id: 'ORDER-1', customerId: 'CUST-42', offerCode: 'FIBRE-2G', postalCode: '87000', city: 'Limoges',
  status: 'PENDING_PROVISIONING', history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING'],
  lineId: null, invoiceId: null, failureReason: null, placedAt: '2026-12-09T08:00:00Z', ...patch,
});

describe('OrderDetailComponent', () => {
  let fixture: ComponentFixture<OrderDetailComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [OrderDetailComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(OrderDetailComponent);
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
  });

  afterEach(() => http.verify());

  function search(o: Order, commands: string[]) {
    fixture.componentInstance.orderId = o.id;
    fixture.componentInstance.load();
    http.expectOne(`/api/orders/${o.id}`).flush(o);
    http.expectOne(`/api/orders/${o.id}/saga-commands`).flush(commands);
    fixture.detectChanges();
  }

  it('affiche l\'état, l\'historique et les commandes émises', () => {
    search(order(), ['CheckEligibility', 'ProvisionLine']);

    expect(el.querySelector('h2')?.textContent).toContain('Provisioning en attente');
    expect(el.querySelectorAll('.history li').length).toBe(2);
    expect(el.querySelector('.commands')?.textContent).toContain('ProvisionLine');
  });

  it('ne propose que les réponses attendues à cette étape', () => {
    search(order(), []);

    const labels = Array.from(el.querySelectorAll('.replies button')).map((b) => b.textContent?.trim());
    expect(labels).toEqual(['LINE_PROVISIONED', 'PROVISIONING_FAILED']);
  });

  it('force une réponse de provisioning et rafraîchit l\'affichage', () => {
    search(order(), ['CheckEligibility', 'ProvisionLine']);

    (el.querySelector('.replies button') as HTMLButtonElement).click();
    const req = http.expectOne('/api/orders/ORDER-1/saga-replies');
    expect(req.request.body.type).toBe('LINE_PROVISIONED');
    expect(req.request.body.lineId).toMatch(/^LINE-MANUEL-/);
    req.flush({ outcome: 'APPLIED', order: order({ status: 'PENDING_BILLING', lineId: 'LINE-MANUEL-1',
      history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING'] }) });
    http.expectOne('/api/orders/ORDER-1/saga-commands').flush(['CheckEligibility', 'ProvisionLine', 'BillCustomer']);
    fixture.detectChanges();

    expect(el.querySelector('h2')?.textContent).toContain('Facturation en attente');
    expect(el.querySelector('.commands')?.textContent).toContain('BillCustomer');
  });

  it('propose l\'annulation uniquement avant l\'éligibilité', () => {
    search(order({ status: 'PENDING_ELIGIBILITY', history: ['PENDING_ELIGIBILITY'] }), ['CheckEligibility']);

    expect(el.querySelector('button.danger')).not.toBeNull();
  });

  it('signale une commande introuvable', () => {
    fixture.componentInstance.orderId = 'X';
    fixture.componentInstance.load();
    http.expectOne('/api/orders/X').flush({}, { status: 404, statusText: 'Not Found' });
    // forkJoin annule la seconde requête dès que la première échoue.
    expect(http.match('/api/orders/X/saga-commands')[0].cancelled).toBeTrue();
    fixture.detectChanges();

    expect(el.querySelector('[role=alert]')?.textContent).toContain('introuvable');
  });
});
