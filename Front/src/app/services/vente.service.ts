import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Vente } from '../models/vente.model';
import { RecuVente, VenteCaisseRequest } from '../models/vente-caisse.model';
import { CrudService, normaliser } from './crud.service';

@Injectable({ providedIn: 'root' })
export class VenteService extends CrudService<Vente> {
  constructor(http: HttpClient) {
    super(http, 'ventes');
  }

  validerCaisse(vente: VenteCaisseRequest): Observable<RecuVente> {
    return this.http.post<RecuVente>(this.url, vente);
  }

  historique(): Observable<Vente[]> {
    return this.http.get<Record<string, unknown>[]>(this.url).pipe(
      map((ventes) => ventes.map((ligne) => {
        const vente = normaliser(ligne) as unknown as Vente;
        const dateVente = ligne['DateVente'] ?? ligne['dateVente'];
        return {
          ...vente,
          dateVente: typeof dateVente === 'string' ? dateVente : vente.dateVente
        };
      }))
    );
  }

  lireRecu(idVente: number): Observable<RecuVente> {
    return this.http.get<RecuVente>(`${this.url}/${idVente}`);
  }

  annulerVente(idVente: number, motif: string): Observable<void> {
    return this.http.post<void>(`${this.url}/${idVente}/annulation`, { motif });
  }
}
