import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import {
  JourCalendrier,
  RapportJournalier
} from '../../models/rapport-journalier.model';
import { RapportService } from '../../services/rapport.service';

interface CelluleCalendrier {
  date: string;
  jour: number;
  donnees?: JourCalendrier;
}

interface PointGraphique {
  date: string;
  jour: number;
  x: number;
  y: number;
  chiffreAffaires: number;
  afficherJour: boolean;
}

interface GraduationGraphique {
  valeur: number;
  y: number;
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
  pointsGraphique: PointGraphique[] = [];
  graduationsGraphique: GraduationGraphique[] = [];
  cheminGraphique = '';
  zoneGraphique = '';

  chargementCalendrier = false;
  chargementRapport = false;
  erreur = '';
  private calendrierRequestId = 0;
  private rapportRequestId = 0;
  private readonly graphiqueXDebut = 76;
  private readonly graphiqueXFin = 748;
  private readonly graphiqueYHaut = 18;
  private readonly graphiqueYBas = 244;

  constructor(
    private rapportService: RapportService,
    private changeDetector: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerCalendrier();
  }

  get libelleMois(): string {
    return `${this.moisNoms[this.mois - 1]} ${this.annee}`;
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

  formatMontantAxe(montant: number): string {
    return new Intl.NumberFormat('fr-FR', { notation: 'compact', maximumFractionDigits: 1 }).format(montant);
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
    this.pointsGraphique = [];
    this.graduationsGraphique = [];
    this.cheminGraphique = '';
    this.zoneGraphique = '';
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
    this.construireGraphique(jours);
  }

  private construireGraphique(jours: JourCalendrier[]): void {
    const montantMax = Math.max(0, ...jours.map((jour) => Number(jour.chiffreAffaires) || 0));
    const pasBrut = montantMax > 0 ? montantMax / 4 : 250;
    const ordre = Math.pow(10, Math.floor(Math.log10(pasBrut)));
    const pas = Math.ceil(pasBrut / ordre) * ordre;
    const maximum = pas * 4;
    const hauteur = this.graphiqueYBas - this.graphiqueYHaut;
    const largeur = this.graphiqueXFin - this.graphiqueXDebut;

    this.graduationsGraphique = Array.from({ length: 5 }, (_, index) => ({
      valeur: maximum * index / 4,
      y: this.graphiqueYBas - hauteur * index / 4
    }));
    this.pointsGraphique = jours.map((jour, index) => ({
      date: jour.date,
      jour: index + 1,
      x: this.graphiqueXDebut + (jours.length > 1 ? largeur * index / (jours.length - 1) : largeur / 2),
      y: this.graphiqueYBas - hauteur * (Number(jour.chiffreAffaires) || 0) / maximum,
      chiffreAffaires: Number(jour.chiffreAffaires) || 0,
      afficherJour: index === 0 || (index + 1) % 5 === 0 || index === jours.length - 1
    }));

    this.cheminGraphique = this.pointsGraphique
      .map((point, index) => `${index === 0 ? 'M' : 'L'} ${point.x} ${point.y}`)
      .join(' ');
    if (this.pointsGraphique.length > 0) {
      const premier = this.pointsGraphique[0];
      const dernier = this.pointsGraphique[this.pointsGraphique.length - 1];
      this.zoneGraphique = `${this.cheminGraphique} L ${dernier.x} ${this.graphiqueYBas} L ${premier.x} ${this.graphiqueYBas} Z`;
    } else {
      this.zoneGraphique = '';
    }
  }

  private dateIso(date: Date): string {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  }
}
