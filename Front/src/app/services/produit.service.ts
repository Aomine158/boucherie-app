import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Produit } from '../models/produit.model';
import { CrudService, normaliser } from './crud.service';

@Injectable({ providedIn: 'root' })
export class ProduitService extends CrudService<Produit> {
  constructor(http: HttpClient) {
    super(http, 'produits');
  }

  // GET /api/produits/recherche?prefixe=ba&prixMin=500&prixMax=1000
  rechercher(prefixe: string, prixMin: number | null, prixMax: number | null): Observable<Produit[]> {
    let params = new HttpParams();
    if (prefixe) {
      params = params.set('prefixe', prefixe);
    }
    if (prixMin !== null) {
      params = params.set('prixMin', String(prixMin));
    }
    if (prixMax !== null) {
      params = params.set('prixMax', String(prixMax));
    }
    return this.lire(this.url + '/recherche', params);
  }

  private lire(adresse: string, params: HttpParams): Observable<Produit[]> {
    return this.http
      .get<Record<string, any>[]>(adresse, { params })
      .pipe(map((lignes) => lignes.map((l) => normaliser(l) as unknown as Produit)));
  }
}
