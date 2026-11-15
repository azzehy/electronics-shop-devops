import { Produit } from './product';

export interface CartItem {
  product: Produit;
  quantity: number;
}
