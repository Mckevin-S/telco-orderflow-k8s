import { Component, inject, OnInit, signal } from '@angular/core';
import { MigrationApiService, MigrationStatus } from './migration-api.service';

@Component({
  selector: 'app-migration',
  standalone: true,
  template: `
    <h1>Migration du middleware legacy</h1>
    @if (status(); as s) {
      <p class="progress-label">{{ s.migrated }} / {{ s.total }} fonctionnalités migrées</p>
      <div class="bar" role="progressbar" [attr.aria-valuenow]="s.progressPercent" aria-valuemin="0" aria-valuemax="100">
        <span [style.width.%]="s.progressPercent"></span>
      </div>
      <table>
        <thead><tr><th>Fonctionnalité</th><th>Chemin</th><th>Servie par</th></tr></thead>
        <tbody>
          @for (r of s.routes; track r.feature) {
            <tr>
              <td>{{ r.feature }}</td>
              <td><code>{{ r.path }}</code></td>
              <td [class]="r.target === 'NEW' ? 'new' : 'legacy'">{{ r.target === 'NEW' ? 'Nouveau service' : 'Legacy' }}</td>
            </tr>
          }
        </tbody>
      </table>
    } @else if (error()) {
      <p role="alert">Passerelle injoignable.</p>
    } @else {
      <p>Chargement…</p>
    }
  `,
  styles: [`
    .bar { height: 12px; background: #e5e7eb; border-radius: 6px; overflow: hidden; margin-bottom: 1rem; }
    .bar span { display: block; height: 100%; background: #16a34a; }
    table { border-collapse: collapse; width: 100%; background: #fff; }
    th, td { text-align: left; padding: .5rem; border-bottom: 1px solid #e5e7eb; }
    .new { color: #15803d; font-weight: 600; } .legacy { color: #b45309; }
  `],
})
export class MigrationComponent implements OnInit {
  private readonly api = inject(MigrationApiService);
  readonly status = signal<MigrationStatus | null>(null);
  readonly error = signal(false);

  ngOnInit(): void {
    this.api.status().subscribe({ next: (s) => this.status.set(s), error: () => this.error.set(true) });
  }
}
