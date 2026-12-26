# Front

This project was generated using [Angular CLI](https://github.com/angular/angular-cli) version 22.2.3.

## Development server

To start a local development server, run:

```bash
ng serve
```

Once the server is running, open your browser and navigate to `http://localhost:4200/`. The application will automatically reload whenever you modify any of the source files.

## Code scaffolding

Angular CLI includes powerful code scaffolding tools. To generate a new component, run:

```bash
ng generate component component-name
```

For a complete list of available schematics (such as `components`, `directives`, or `pipes`), run:

```bash
ng generate --help
```

## Building

To build the project run:

```bash
ng build
```

This will compile your project and store the build artifacts in the `dist/` directory. By default, the production build optimizes your application for performance and speed.

## Running unit tests

To execute unit tests with the [Vitest](https://vitest.dev/) test runner, use the following command:

```bash
ng test
```

## Running end-to-end tests

For end-to-end (e2e) testing, run:

```bash
ng e2e
```

## Caisse et impression des reçus

La page **Caisse** permet de rechercher les produits, vendre à la pièce ou au
kilogramme (avec saisie possible en grammes), vérifier le stock et valider un
ticket. Les ventes et leurs lignes sont enregistrées ensemble par l'API et le
stock est décrémenté dans la même transaction.

Avant le premier lancement, sauvegardez la base `datademo` puis exécutez
`../Gestion_Stock_api/migration_caisse.sql` dans SQL Server Management Studio.
La migration conserve les ventes et attribue l'unité `PIECE` aux produits déjà
présents. Pour charger le catalogue de démonstration boucherie, exécutez ensuite
`../Gestion_Stock_api/seed_datademo.sql`.

Ce seed remplace en place les produits par 25 viandes/coupes, certaines vendues
au kg et d'autres à la pièce. Le prix et le stock utilisent l'unité du produit;
les stocks de démonstration sont réinitialisés à chaque exécution. Il conserve
les IDs, les ventes et leurs reçus (dont les désignations historiques), mais les
anciennes commandes et entrées de stock liées aux mêmes produits afficheront
les nouvelles désignations. Ne l'exécutez pas sur des stocks réels.
Les stocks existants ne sont pas recalculés à partir des ventes historiques :
contrôlez le stock physique avant d'utiliser la caisse.

Après validation, cliquez sur **Imprimer** et sélectionnez l'imprimante thermique
et son format de papier 58 mm ou 80 mm dans la boîte d'impression du navigateur.
L'impression silencieuse/directe dépend des autorisations du navigateur et de la
configuration de l'imprimante du poste.

Angular CLI does not come with an end-to-end testing framework by default. You can choose one that suits your needs.

## Additional Resources

For more information on using the Angular CLI, including detailed command references, visit the [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli) page.
