import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ApercuApprovisionnement,
  LigneApprovisionnement,
  NouveauProduitApprovisionnement,
  ReponseNouveauProduitApprovisionnement,
  ReponseApprovisionnement
} from '../models/approvisionnement.model';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class StockService {
  private readonly url = environment.apiUrl + '/stocks';

  constructor(private readonly http: HttpClient) {}

  apercu(lignes: LigneApprovisionnement[]): Observable<ApercuApprovisionnement> {
    return this.http.post<ApercuApprovisionnement>(this.url + '/approvisionnements/apercu', { lignes });
  }

  enregistrer(lignes: LigneApprovisionnement[]): Observable<ReponseApprovisionnement> {
    return this.http.post<ReponseApprovisionnement>(this.url + '/approvisionnements', { lignes });
  }

  creerProduitAvecApprovisionnement(
    produit: NouveauProduitApprovisionnement
  ): Observable<ReponseNouveauProduitApprovisionnement> {
    return this.http.post<ReponseNouveauProduitApprovisionnement>(this.url + '/nouveau-produit', produit);
  }
}
