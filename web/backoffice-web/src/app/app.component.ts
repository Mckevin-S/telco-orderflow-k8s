import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header>
      <strong>OrderFlow · Back-office</strong>
      <nav>
        <a routerLink="/commandes" routerLinkActive="active">Commandes</a>
        <a routerLink="/migration" routerLinkActive="active">Migration</a>
      </nav>
    </header>
    <main><router-outlet /></main>
  `,
  styles: [`
    header { display: flex; justify-content: space-between; padding: 1rem 2rem; background: #0f172a; color: #fff; }
    nav a { color: #cbd5e1; margin-left: 1rem; text-decoration: none; } nav a.active { color: #fff; font-weight: 600; }
    main { max-width: 60rem; margin: 2rem auto; padding: 0 1rem; }
  `],
})
export class AppComponent {}
