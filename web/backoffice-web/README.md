# backoffice-web (Angular 19)

Back-office des conseillers : suivi d'une commande (état, historique de la saga, commandes émises),
annulation, réponse forcée d'un participant en cas d'incident, et avancement de la migration strangler fig.

```bash
npm ci
npm start            # http://localhost:4200, proxy vers la passerelle (localhost:8080)
npm run test:ci      # Karma + Jasmine, Chrome headless (CHROME_BIN), couverture lcov
npx playwright test  # E2E, API simulée
```
