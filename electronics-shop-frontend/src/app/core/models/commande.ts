import { ArticleLigneCommande } from './article-commande';

export interface CommandeRequest {
  articleLigneCommandeDtoList: ArticleLigneCommande[];
  nom: string;
  prenom: string;
  email: string;
}
