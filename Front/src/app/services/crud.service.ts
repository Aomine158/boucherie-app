import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiMessage } from '../models/api-response.model';

// Convertit une date renvoyee par l'API en texte AAAA-MM-JJ.
function versDateIso(valeur: any): any {
  if (valeur === null || valeur === undefined) {
    return null;
  }
  if (typeof valeur === 'number') {
    return new Date(valeur).toISOString().slice(0, 10);
  }
  if (Array.isArray(valeur) && valeur.length >= 3) {
    const mois = String(valeur[1]).padStart(2, '0');
    const jour = String(valeur[2]).padStart(2, '0');
    return valeur[0] + '-' + mois + '-' + jour;
  }
  if (typeof valeur === 'string') {
    return valeur.slice(0, 10);
  }
  return valeur;
}

// Les lignes renvoyees par les procedures stockees ont des cles du type "IdProduit".
// On les met en camelCase ("idProduit") pour qu'elles correspondent aux modeles.
export function normaliser(ligne: Record<string, any>): Record<string, any> {
  const resultat: Record<string, any> = {};
  for (const cle of Object.keys(ligne)) {
    const nouvelleCle = cle.charAt(0).toLowerCase() + cle.slice(1);
    let valeur = ligne[cle];
    if (nouvelleCle.startsWith('date')) {
      valeur = versDateIso(valeur);
    }
    resultat[nouvelleCle] = valeur;
  }
  return resultat;
}

// Service de base : lister, ajouter, modifier, supprimer sur /api/<endpoint>.
export abstract class CrudService<T> {
  protected constructor(protected http: HttpClient, protected endpoint: string) {}

  protected get url(): string {
    return environment.apiUrl + '/' + this.endpoint;
  }

  lister(): Observable<T[]> {
    return this.http
      .get<Record<string, any>[]>(this.url)
      .pipe(map((lignes) => lignes.map((l) => normaliser(l) as unknown as T)));
  }

  ajouter(element: Partial<T>): Observable<ApiMessage> {
    return this.http.post<ApiMessage>(this.url, element);
  }

  modifier(id: number, element: Partial<T>): Observable<ApiMessage> {
    return this.http.put<ApiMessage>(this.url + '/' + id, element);
  }

  supprimer(id: number): Observable<ApiMessage> {
    return this.http.delete<ApiMessage>(this.url + '/' + id);
  }
}
