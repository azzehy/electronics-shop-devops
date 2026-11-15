import { Injectable } from '@angular/core';
import { CartItem } from '../models/cart-item';
import { Produit } from '../models/product';
import { ArticleLigneCommande } from '../models/article-commande';

@Injectable({
  providedIn: 'root'
})
export class CartService {

  private cartItems: CartItem[] = [];
  private storageKey = 'cart';

  constructor() {
    this.loadCart();
  }

  // Load cart from localStorage
  private loadCart(): void {
    const data = localStorage.getItem(this.storageKey);
    if (data) {
      this.cartItems = JSON.parse(data);
    }
  }

  // Save cart
  private saveCart(): void {
    localStorage.setItem(this.storageKey, JSON.stringify(this.cartItems));
  }

  // Add product
  addToCart(product: Produit): void {
    const item = this.cartItems.find(i => i.product.id === product.id);

    if (item) {
      item.quantity++;
    } else {
      this.cartItems.push({ product, quantity: 1 });
    }

    this.saveCart();
  }

  // Remove product
  removeFromCart(productId: string): void {
    this.cartItems = this.cartItems.filter(
      item => item.product.id !== productId
    );
    this.saveCart();
  }

  // Clear cart
  clearCart(): void {
    this.cartItems = [];
    localStorage.removeItem(this.storageKey);
  }

  // Get items
  getCartItems(): CartItem[] {
    return this.cartItems;
  }

  // Total price
  getTotal(): number {
    return this.cartItems.reduce(
      (total, item) => total + item.product.prix * item.quantity,
      0
    );
  }

  // Build backend DTO
  buildArticleCommandeList(): ArticleLigneCommande[] {
    return this.cartItems.map(item => ({
      skuCode: item.product.id,
      prix: item.product.prix,
      quantite: item.quantity
    }));
  }
}
