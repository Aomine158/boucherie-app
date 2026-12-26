import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';

import { CrudComponent } from './crud.component';
import { CaisseComponent } from '../caisse/caisse.component';
import { ApprovisionnementComponent } from '../approvisionnement/approvisionnement.component';
import { HistoriqueVentesComponent } from '../historique-ventes/historique-ventes.component';

@NgModule({
  declarations: [CrudComponent, CaisseComponent, ApprovisionnementComponent, HistoriqueVentesComponent],
  imports: [CommonModule, FormsModule, RouterModule],
  exports: [CrudComponent]
})
export class CrudModule { }
