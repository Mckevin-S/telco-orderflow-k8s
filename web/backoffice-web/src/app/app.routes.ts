import { Routes } from '@angular/router';
import { OrderDetailComponent } from './orders/order-detail.component';
import { MigrationComponent } from './migration/migration.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'commandes' },
  { path: 'commandes', component: OrderDetailComponent, title: 'Commandes' },
  { path: 'migration', component: MigrationComponent, title: 'Migration' },
];
