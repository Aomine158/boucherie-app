import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { LigneVente } from '../models/ligne-vente.model';
import { CrudService } from './crud.service';

@Injectable({ providedIn: 'root' })
export class LigneVenteService extends CrudService<LigneVente> {
  constructor(http: HttpClient) {
    super(http, 'lignes-ventes');
  }
}
