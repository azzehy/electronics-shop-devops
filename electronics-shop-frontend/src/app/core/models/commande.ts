import { ArticleLigneCommande } from './article-commande';

export interface CommandeRequest {
  articleLigneCommandeDtoList: ArticleLigneCommande[];
  nom: string;
  prenom: string;
  email: string;
}

/** 201 answer of Commande: the order number of the placed order. */
export interface CommandeReponse {
  numCommande: string;
  message: string;
}
