import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { RecuVente } from '../../models/vente-caisse.model';
import { Vente } from '../../models/vente.model';
import { VenteService } from '../../services/vente.service';

@Component({
  selector: 'app-historique-ventes',
  templateUrl: './historique-ventes.component.html',
  styleUrls: ['./historique-ventes.component.scss'],
  standalone: false
})
export class HistoriqueVentesComponent implements OnInit {
  ventes: Vente[] = [];
  recherche = '';
  dateDebut = '';
  dateFin = '';
  page = 1;
  readonly taillePage = 10;
  chargement = false;
  erreur = '';

  venteSelectionnee: RecuVente | null = null;
  chargementDetail = false;
  erreurDetail = '';
  private detailRequestId = 0;

  constructor(
    private readonly venteService: VenteService,
    private readonly changeDetector: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.charger();
  }

  get periodeInvalide(): boolean {
    return Boolean(this.dateDebut && this.dateFin && this.dateDebut > this.dateFin);
  }

  get ventesFiltrees(): Vente[] {
    if (this.periodeInvalide) {
      return [];
    }
    const recherche = this.normaliser(this.recherche);
    return this.ventes.filter((vente) => {
      const date = vente.dateVente.slice(0, 10);
      if (this.dateDebut && date < this.dateDebut) return false;
      if (this.dateFin && date > this.dateFin) return false;
      if (!recherche) return true;
      return this.normaliser(this.numeroVente(vente.idVente)).includes(recherche)
        || (vente.idVente !== undefined && String(vente.idVente).includes(recherche));
    });
  }

  get ventesPage(): Vente[] {
    const debut = (this.page - 1) * this.taillePage;
    return this.ventesFiltrees.slice(debut, debut + this.taillePage);
  }

  get nbPages(): number {
    return Math.max(1, Math.ceil(this.ventesFiltrees.length / this.taillePage));
  }

  get chiffreAffaires(): number {
    return this.ventesFiltrees
      .filter((vente) => vente.statut === 'VALIDEE')
      .reduce((total, vente) => total + (vente.montantTotal ?? 0), 0);
  }

  charger(): void {
    this.chargement = true;
    this.erreur = '';
    this.venteService.historique().subscribe({
      next: (ventes) => {
        this.ventes = ventes;
        this.page = 1;
        this.chargement = false;
        this.changeDetector.markForCheck();
      },
      error: (erreur) => {
        this.chargement = false;
        this.erreur = this.messageErreur(erreur, 'Impossible de charger l’historique des ventes.');
        this.changeDetector.markForCheck();
      }
    });
  }

  ouvrirDetail(vente: Vente): void {
    if (!vente.idVente) {
      this.erreur = 'Cette vente ne possède pas de numéro valide.';
      return;
    }
    const requete = ++this.detailRequestId;
    this.venteSelectionnee = null;
    this.chargementDetail = true;
    this.erreurDetail = '';
    this.venteService.lireRecu(vente.idVente).subscribe({
      next: (recu) => {
        if (requete !== this.detailRequestId) return;
        this.venteSelectionnee = recu;
        this.chargementDetail = false;
        this.changeDetector.markForCheck();
      },
      error: (erreur) => {
        if (requete !== this.detailRequestId) return;
        this.chargementDetail = false;
        this.erreurDetail = this.messageErreur(erreur, 'Impossible de charger le détail de cette vente.');
        this.changeDetector.markForCheck();
      }
    });
  }

  fermerDetail(): void {
    this.detailRequestId++;
    this.venteSelectionnee = null;
    this.chargementDetail = false;
    this.erreurDetail = '';
  }

  numeroVente(idVente: number | undefined): string {
    return idVente === undefined ? 'Vente —' : `V-${String(idVente).padStart(8, '0')}`;
  }

  formatDateHeure(date: string | null | undefined): string {
    if (!date) return '—';
    const valeur = new Date(date);
    return Number.isNaN(valeur.getTime())
      ? date
      : valeur.toLocaleString('fr-FR', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      });
  }

  formatMontant(montant: number | null | undefined): string {
    if (montant === null || montant === undefined || !Number.isFinite(montant)) {
      return '—';
    }
    return `${montant.toLocaleString('fr-FR', {
      minimumFractionDigits: 0,
      maximumFractionDigits: 2
    })} FCFA`;
  }

  formatQuantite(quantite: number, uniteMesure: string): string {
    const decimales = uniteMesure === 'KG' ? 3 : 0;
    const valeur = Number(quantite).toLocaleString('fr-FR', { maximumFractionDigits: decimales });
    return `${valeur} ${uniteMesure === 'KG' ? 'kg' : 'pièce(s)'}`;
  }

  private normaliser(valeur: string): string {
    return valeur.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('fr');
  }

  private messageErreur(erreur: any, messageDefaut: string): string {
    const detail = erreur?.error?.detail ?? erreur?.error?.message;
    return typeof detail === 'string' ? detail : messageDefaut;
  }
}
