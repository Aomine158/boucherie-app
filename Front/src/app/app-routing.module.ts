import { NgModule } from '@angular/core';
import { ExtraOptions, RouterModule, Routes } from '@angular/router';
import { MenuTabComponent } from './layouts/menu-tab/menu-tab.component';
import { CrudComponent } from './pages/crud/crud.component';
import { CaisseComponent } from './pages/caisse/caisse.component';
import { ApprovisionnementComponent } from './pages/approvisionnement/approvisionnement.component';
import { HistoriqueVentesComponent } from './pages/historique-ventes/historique-ventes.component';

const routes: Routes = [
  {
    path: '',
    component: MenuTabComponent,
    children: [
      { path: '', redirectTo: 'home/dashboard', pathMatch: 'full' },
      {
        path: 'home/dashboard',
        loadChildren: () => import('./pages/dashboard/dashboard.module').then(m => m.DashboardModule)
      },
      // La page generique est reservee aux tables de gestion du catalogue.
      { path: 'produits', component: CrudComponent, data: { entity: 'produits' } },
      { path: 'stocks', component: ApprovisionnementComponent },
      { path: 'ventes', component: HistoriqueVentesComponent },
      { path: 'caisse', component: CaisseComponent },
      { path: 'lignes-ventes', redirectTo: 'ventes' },
      { path: '**', redirectTo: 'home/dashboard' }
    ]
  }
];

const routerOptions: ExtraOptions = {
  useHash: true,
  anchorScrolling: 'enabled',
  onSameUrlNavigation: 'reload'
};

@NgModule({
  imports: [RouterModule.forRoot(routes, routerOptions)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
