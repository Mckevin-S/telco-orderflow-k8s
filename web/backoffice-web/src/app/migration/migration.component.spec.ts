import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MigrationComponent } from './migration.component';

describe('MigrationComponent', () => {
  it('affiche l\'avancement et la cible de chaque route', () => {
    TestBed.configureTestingModule({
      imports: [MigrationComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(MigrationComponent);
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    http.expectOne('/migration/routes').flush({
      migrated: 1, total: 3, progressPercent: 33,
      routes: [
        { feature: 'prise-de-commande', path: '/api/orders/**', target: 'NEW' },
        { feature: 'eligibilite', path: '/api/eligibility/**', target: 'LEGACY' },
        { feature: 'recherche-historique', path: '/api/history/orders/**', target: 'LEGACY' },
      ],
    });
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('1 / 3 fonctionnalités migrées');
    expect(el.querySelector('[role=progressbar]')?.getAttribute('aria-valuenow')).toBe('33');
    expect(el.querySelectorAll('td.new').length).toBe(1);
    expect(el.querySelectorAll('td.legacy').length).toBe(2);
    http.verify();
  });
});
