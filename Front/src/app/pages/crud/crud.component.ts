import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';

import { DEVISE, ENTITIES, EntityConfig, FieldConfig, formaterDate } from '../../models/entities.config';
import { CrudService } from '../../services/crud.service';
import { ProduitService } from '../../services/produit.service';

type Ligne = Record<string, any>;

interface Option {
  value: any;
  label: string;
}

interface Message {
  type: 'success' | 'danger';
  texte: string;
}

@Component({
  selector: 'app-crud',
  templateUrl: './crud.component.html',
  styleUrls: ['./crud.component.scss'],
  standalone: false
})
export class CrudComponent implements OnInit, OnDestroy {
  config: EntityConfig;

  lignes: Ligne[] = [];
  chargement = false;
  message: Message | null = null;

  // Filtre et pagination du tableau
  filtre = '';
  page = 1;
  taillePage = 10;

  // Formulaire (fenetre modale)
  formulaireOuvert = false;
  idEnEdition: number | null = null;
  donnees: Ligne = {};
  envoiEnCours = false;

  // Listes deroulantes pour les références.
  optionsChamps: Record<string, Option[]> = {};
  private references: Record<string, Ligne[]> = {};

  rech = { prefixe: '', prixMin: null as number | null, prixMax: null as number | null };

  private services: Record<string, CrudService<any>>;
  private messageTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor(
    route: ActivatedRoute,
    private changeDetector: ChangeDetectorRef,
    private produitService: ProduitService
  ) {
    this.config = ENTITIES[route.snapshot.data['entity']] ?? ENTITIES['produits'];
    this.services = {
      'produits': produitService
    };
  }

  ngOnInit(): void {
    this.construireOptions();
    this.chargerReferences();
    this.charger();
  }

  ngOnDestroy(): void {
    this.annulerMessageTimeout();
  }

  fermerMessage(): void {
    this.effacerMessage();
  }

  get service(): CrudService<any> {
    return this.services[this.config.key];
  }

  // ---------- Chargement ----------

  charger(): void {
    this.chargement = true;
    this.service.lister().subscribe({
      next: (lignes) => {
        this.lignes = lignes as Ligne[];
        this.page = 1;
        this.chargement = false;
        this.changeDetector.markForCheck();
      },
      error: (err) => this.afficherErreur(err)
    });
  }

  private chargerReferences(): void {
    const entites = new Set<string>();
    for (const champ of this.config.fields) {
      if (champ.reference) {
        entites.add(champ.reference.entity);
      }
    }
    entites.forEach((entite) => {
      this.services[entite].lister().subscribe({
        next: (lignes) => {
          this.references[entite] = lignes as Ligne[];
          this.construireOptions();
          this.changeDetector.markForCheck();
        },
        error: (err) => this.afficherErreur(err)
      });
    });
  }

  private construireOptions(): void {
    const resultat: Record<string, Option[]> = {};
    for (const champ of this.config.fields) {
      if (champ.reference) {
        const reference = champ.reference;
        const idKey = ENTITIES[reference.entity].idKey;
        resultat[champ.key] = (this.references[reference.entity] ?? []).map((ligne) => ({
          value: ligne[idKey],
          label: reference.label(ligne)
        }));
      } else if (champ.options) {
        resultat[champ.key] = champ.options.map((o) => ({ value: o, label: o }));
      }
    }
    this.optionsChamps = resultat;
  }

  // ---------- Affichage ----------

  get lignesFiltrees(): Ligne[] {
    const texte = this.filtre.trim().toLowerCase();
    if (!texte) {
      return this.lignes;
    }
    return this.lignes.filter((ligne) => {
      const identifiant = String(ligne[this.config.idKey] ?? '').toLowerCase();
      if (identifiant.includes(texte)) {
        return true;
      }
      return this.config.fields.some((champ) => this.afficher(ligne, champ).toLowerCase().includes(texte));
    });
  }

  get nbPages(): number {
    return Math.max(1, Math.ceil(this.lignesFiltrees.length / this.taillePage));
  }

  get lignesPage(): Ligne[] {
    const debut = (this.page - 1) * this.taillePage;
    return this.lignesFiltrees.slice(debut, debut + this.taillePage);
  }

  afficher(ligne: Ligne, champ: FieldConfig): string {
    const valeur = ligne[champ.key];
    if (valeur === null || valeur === undefined || valeur === '') {
      return '—';
    }
    if (champ.reference) {
      const option = (this.optionsChamps[champ.key] ?? []).find((o) => o.value === valeur);
      return option ? option.label : String(valeur);
    }
    if (champ.type === 'date') {
      return formaterDate(valeur);
    }
    if (champ.money) {
      return Number(valeur).toLocaleString('fr-FR') + ' ' + DEVISE;
    }
    return String(valeur);
  }

  classeStatut(valeur: any): string {
    if (valeur === 'Livree') {
      return 'bg-label-success';
    }
    if (valeur === 'En cours') {
      return 'bg-label-warning';
    }
    return 'bg-label-secondary';
  }

  // ---------- Formulaire ----------

  ouvrirAjout(): void {
    this.idEnEdition = null;
    this.donnees = {};
    for (const champ of this.config.fields) {
      this.donnees[champ.key] = null;
    }
    this.effacerMessage();
    this.formulaireOuvert = true;
  }

  ouvrirModification(ligne: Ligne): void {
    this.idEnEdition = ligne[this.config.idKey];
    this.donnees = {};
    for (const champ of this.config.fields) {
      const valeur = ligne[champ.key];
      this.donnees[champ.key] = valeur === undefined ? null : valeur;
    }
    this.effacerMessage();
    this.formulaireOuvert = true;
  }

  fermer(): void {
    this.formulaireOuvert = false;
    this.envoiEnCours = false;
  }

  // Prepare le JSON envoye a l'API (champs vides -> null, nombres -> number).
  private construireCorps(): Ligne {
    const corps: Ligne = {};
    for (const champ of this.config.fields) {
      const valeur = this.donnees[champ.key];
      if (valeur === null || valeur === undefined || valeur === '') {
        corps[champ.key] = null;
      } else if (champ.type === 'number') {
        corps[champ.key] = Number(valeur);
      } else {
        corps[champ.key] = valeur;
      }
    }
    return corps;
  }

  enregistrer(): void {
    this.envoiEnCours = true;
    const corps = this.construireCorps();
    const appel: Observable<any> =
      this.idEnEdition === null
        ? this.service.ajouter(corps)
        : this.service.modifier(this.idEnEdition, corps);

    appel.subscribe({
      next: (reponse) => {
        this.fermer();
        this.afficherMessage({ type: 'success', texte: reponse?.message ?? 'Enregistrement effectué.' });
        this.changeDetector.markForCheck();
        this.charger();
      },
      error: (err) => {
        this.envoiEnCours = false;
        this.afficherErreur(err);
      }
    });
  }

  supprimer(ligne: Ligne): void {
    const id = ligne[this.config.idKey];
    const confirmation = this.config.key === 'produits'
      ? 'Retirer ce produit du catalogue ? Les ventes et les mouvements de stock historiques seront conservés.'
      : 'Supprimer l’élément n°' + id + ' ?';
    if (!confirm(confirmation)) {
      return;
    }
    this.service.supprimer(id).subscribe({
      next: (reponse) => {
        this.afficherMessage({ type: 'success', texte: reponse?.message ?? 'Suppression effectuée.' });
        this.changeDetector.markForCheck();
        this.charger();
      },
      error: (err) => this.afficherErreur(err)
    });
  }

  // ---------- Recherches (page Produits) ----------

  rechercher(): void {
    const prefixe = this.rech.prefixe.trim();
    const min = this.rech.prixMin;
    const max = this.rech.prixMax;
    if (!prefixe && min === null && max === null) {
      this.afficherMessage({ type: 'danger', texte: 'Indiquez le début du nom ou au moins un prix minimum / maximum.' });
      return;
    }
    if (min !== null && max !== null && min > max) {
      this.afficherMessage({ type: 'danger', texte: 'Le prix minimum ne peut pas dépasser le prix maximum.' });
      return;
    }
    this.executerListe(this.produitService.rechercher(prefixe, min, max));
  }

  reinitialiser(): void {
    this.rech = { prefixe: '', prixMin: null, prixMax: null };
    this.effacerMessage();
    this.charger();
  }

  private executerListe(source: Observable<any[]>): void {
    this.chargement = true;
    this.effacerMessage();
    source.subscribe({
      next: (lignes) => {
        this.lignes = lignes as Ligne[];
        this.page = 1;
        this.chargement = false;
        this.changeDetector.markForCheck();
      },
      error: (err) => this.afficherErreur(err)
    });
  }

  // ---------- Erreurs ----------

  private afficherErreur(err: any): void {
    this.chargement = false;
    let texte = 'Une erreur est survenue.';
    if (err && err.status === 0) {
      texte = 'Impossible de joindre l’API. Vérifiez que Spring Boot tourne sur le port 8083.';
    } else if (err && err.status === 500) {
      texte = 'Opération refusée par la base de données (élément utilisé ailleurs ou données invalides).';
    } else if (err && err.status === 400) {
      texte = 'Requête invalide : vérifiez les valeurs saisies.';
    } else if (err && err.status === 404) {
      texte = 'Route introuvable côté API (' + (err.url ?? '') + ').';
    } else if (err && err.status === 409) {
      const detail = err.error?.detail ?? err.error?.message;
      texte = typeof detail === 'string'
        ? detail
        : 'Cet article existe déjà dans le catalogue.';
    }
    this.afficherMessage({ type: 'danger', texte });
    this.changeDetector.markForCheck();
  }

  private afficherMessage(message: Message): void {
    this.annulerMessageTimeout();
    this.message = message;
    this.messageTimeout = setTimeout(() => {
      this.message = null;
      this.messageTimeout = null;
      this.changeDetector.markForCheck();
    }, 6000);
  }

  private effacerMessage(): void {
    this.annulerMessageTimeout();
    this.message = null;
  }

  private annulerMessageTimeout(): void {
    if (this.messageTimeout !== null) {
      clearTimeout(this.messageTimeout);
      this.messageTimeout = null;
    }
  }
}
