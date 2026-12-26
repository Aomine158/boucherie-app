import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Depense,
  DepenseRequest,
  JourCalendrier,
  RapportJournalier
} from '../models/rapport-journalier.model';

@Injectable({ providedIn: 'root' })
export class RapportService {
  private readonly url = environment.apiUrl + '/rapports';

  constructor(private http: HttpClient) {}

  calendrier(annee: number, mois: number): Observable<JourCalendrier[]> {
    const params = new HttpParams().set('annee', annee).set('mois', mois);
    return this.http.get<JourCalendrier[]>(this.url + '/calendrier', { params });
  }

  journalier(date: string): Observable<RapportJournalier> {
    const params = new HttpParams().set('date', date);
    return this.http.get<RapportJournalier>(this.url + '/journalier', { params });
  }

  ajouterDepense(depense: DepenseRequest): Observable<Depense> {
    return this.http.post<Depense>(this.url + '/depenses', depense);
  }
}
