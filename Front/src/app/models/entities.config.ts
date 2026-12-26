// Description des entites gerees par la page generique pages/crud.

export type FieldType = 'text' | 'number' | 'date' | 'select';

export interface FieldReference {
  entity: string;
  label: (ligne: Record<string, any>) => string;
}

export interface FieldConfig {
  key: string;
  label: string;
  type: FieldType;
  required?: boolean;
  step?: string;
  money?: boolean;
  readOnlyOnEdit?: boolean;
  options?: string[];
  reference?: FieldReference;
}

export interface EntityConfig {
  key: string;
  title: string;
  singulier: string;
  icon: string;
  idKey: string;
  recherche?: boolean;
  readOnly?: boolean;
  fields: FieldConfig[];
}

export const DEVISE = 'FCFA';

export function formaterDate(valeur: any): string {
  if (valeur === null || valeur === undefined || valeur === '') {
    return '';
  }
  const morceaux = String(valeur).split('-');
  if (morceaux.length === 3) {
    return morceaux[2] + '/' + morceaux[1] + '/' + morceaux[0];
  }
  return String(valeur);
}

export const ENTITIES: Record<string, EntityConfig> = {
  'produits': {
    key: 'produits',
    title: 'Produits',
    singulier: 'un produit',
    icon: 'bx-package',
    idKey: 'idProduit',
    recherche: true,
    fields: [
      { key: 'designation', label: 'Désignation', type: 'text', required: true },
      { key: 'prix', label: 'Prix', type: 'number', step: '0.01', money: true, required: true },
      { key: 'quantiteStock', label: 'Quantité en stock', type: 'number', step: '0.001', required: true, readOnlyOnEdit: true },
      { key: 'uniteMesure', label: 'Unité de vente', type: 'select', options: ['PIECE', 'KG'], required: true }
    ]
  },
};
