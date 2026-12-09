import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface MigrationRoute { feature: string; path: string; target: 'LEGACY' | 'NEW'; }
export interface MigrationStatus { routes: MigrationRoute[]; migrated: number; total: number; progressPercent: number; }

@Injectable({ providedIn: 'root' })
export class MigrationApiService {
  private readonly http = inject(HttpClient);

  status(): Observable<MigrationStatus> {
    return this.http.get<MigrationStatus>('/migration/routes');
  }
}
