import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import {
  LigneVenteRapport,
  JourCalendrier,
  RapportJournalier
} from '../../models/rapport-journalier.model';
import { RapportService } from '../../services/rapport.service';

interface CelluleCalendrier {
  date: string;
  jour: number;
  donnees?: JourCalendrier;
}

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss'],
  standalone: false
})
export class DashboardComponent implements OnInit {
  readonly joursSemaine = ['Lun', 'Mar', 'Mer', 'Jeu', 'Ven', 'Sam', 'Dim'];
  readonly moisNoms = [
    'Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin',
    'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre'
  ];
  annee = new Date().getFullYear();
  mois = new Date().getMonth() + 1;
  dateSelectionnee = this.dateIso(new Date());
  cellules: Array<CelluleCalendrier | null> = [];
  rapport: RapportJournalier | null = null;

  chargementCalendrier = false;
  chargementRapport = false;
  erreur = '';
  private calendrierRequestId = 0;
  private rapportRequestId = 0;

  constructor(
    private rapportService: RapportService,
    private changeDetector: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerCalendrier();
  }

  get meilleurArticleKg() {
    return this.rapport?.quantitesParArticle.find((article) => article.uniteMesure === 'KG');
  }

  get meilleurArticlePiece() {
    return this.rapport?.quantitesParArticle.find((article) => article.uniteMesure === 'PIECE');
  }

  get articlesKg() {
    return this.rapport?.quantitesParArticle.filter((article) => article.designation && article.uniteMesure === 'KG') ?? [];
  }

  get articlesPieces() {
    return this.rapport?.quantitesParArticle.filter((article) => article.designation && article.uniteMesure === 'PIECE') ?? [];
  }

  afficherQuantiteVente(ligne: LigneVenteRapport): string {
    const quantite = this.formatQuantite(ligne.quantite);
    return `${quantite} ${this.uniteLibelle(ligne.uniteMesure)}`;
  }

  moisPrecedent(): void {
    if (this.mois === 1) {
      this.mois = 12;
      this.annee--;
    } else {
      this.mois--;
    }
    this.selectionnerPremierJourEtCharger();
  }

  moisSuivant(): void {
    if (this.mois === 12) {
      this.mois = 1;
      this.annee++;
    } else {
      this.mois++;
    }
    this.selectionnerPremierJourEtCharger();
  }

  changerPeriode(): void {
    if (!Number.isInteger(this.annee) || this.annee < 1900 || this.annee > 9998
      || !Number.isInteger(this.mois) || this.mois < 1 || this.mois > 12) {
      this.erreur = 'Sélectionnez un mois et une année valides.';
      return;
    }
    this.selectionnerPremierJourEtCharger();
  }

  selectionnerDate(cellule: CelluleCalendrier | null): void {
    if (!cellule) return;
    this.dateSelectionnee = cellule.date;
    this.chargerRapport();
  }

  imprimerRapport(): void {
    window.print();
  }

  formatMontant(montant: number | null | undefined): string {
    return `${Number(montant ?? 0).toLocaleString('fr-FR', { minimumFractionDigits: 0, maximumFractionDigits: 2 })} FCFA`;
  }

  formatQuantite(quantite: number | null | undefined): string {
    return Number(quantite ?? 0).toLocaleString('fr-FR', { minimumFractionDigits: 0, maximumFractionDigits: 3 });
  }

  formatDateHeure(date: string | null | undefined): string {
    if (!date) return '';
    const valeur = new Date(date);
    return Number.isNaN(valeur.getTime()) ? '' : valeur.toLocaleString('fr-FR');
  }

  formatDateFr(date: string): string {
    const valeur = new Date(`${date}T00:00:00`);
    return valeur.toLocaleDateString('fr-FR', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric'
    });
  }

  uniteLibelle(unite: string | null): string {
    if (unite === 'KG') return 'kg';
    if (unite === 'PIECE') return 'pièce(s)';
    return '';
  }

  statutLibelle(statut: string): string {
    return statut === 'ANNULEE' ? 'Annulée' : 'Validée';
  }

  private selectionnerPremierJourEtCharger(): void {
    this.dateSelectionnee = this.dateIso(new Date(this.annee, this.mois - 1, 1));
    this.chargerCalendrier();
  }

  private chargerCalendrier(): void {
    this.chargementCalendrier = true;
    this.erreur = '';
    const requete = ++this.calendrierRequestId;
    this.rapportService.calendrier(this.annee, this.mois).subscribe({
      next: (jours) => {
        if (requete !== this.calendrierRequestId) return;
        this.construireCalendrier(jours);
        this.chargementCalendrier = false;
        this.chargerRapport();
        this.changeDetector.markForCheck();
      },
      error: (err) => {
        if (requete !== this.calendrierRequestId) return;
        this.chargementCalendrier = false;
        this.erreur = err?.error?.detail || 'Impossible de charger les données du calendrier.';
        this.changeDetector.markForCheck();
      }
    });
  }

  private chargerRapport(): void {
    this.chargementRapport = true;
    this.erreur = '';
    const requete = ++this.rapportRequestId;
    this.rapportService.journalier(this.dateSelectionnee).subscribe({
      next: (rapport) => {
        if (requete !== this.rapportRequestId) return;
        this.rapport = rapport;
        this.chargementRapport = false;
        this.changeDetector.markForCheck();
      },
      error: (err) => {
        if (requete !== this.rapportRequestId) return;
        this.chargementRapport = false;
        this.erreur = err?.error?.detail || 'Impossible de charger le rapport journalier.';
        this.changeDetector.markForCheck();
      }
    });
  }

  private construireCalendrier(jours: JourCalendrier[]): void {
    const parDate = new Map(jours.map((jour) => [jour.date, jour]));
    const premierJourSemaine = new Date(this.annee, this.mois - 1, 1).getDay();
    const decalage = (premierJourSemaine + 6) % 7;
    const nombreJours = new Date(this.annee, this.mois, 0).getDate();
    this.cellules = [
      ...Array<CelluleCalendrier | null>(decalage).fill(null),
      ...Array.from({ length: nombreJours }, (_, index) => {
        const date = this.dateIso(new Date(this.annee, this.mois - 1, index + 1));
        return { date, jour: index + 1, donnees: parDate.get(date) };
      })
    ];
  }

  private dateIso(date: Date): string {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  }
}
