import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

import { CartService } from '../../core/services/cart.service';
import { CommandeService } from '../../core/services/commande.service';
import { CommandeRequest } from '../../core/models/commande';

@Component({
  selector: 'app-checkout',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './checkout.component.html'
})
export class CheckoutComponent {

  nom = '';
  prenom = '';
  email = '';
  loading = false;
  error = '';

  constructor(
    private cartService: CartService,
    private commandeService: CommandeService,
    private router: Router
  ) {}

  submit(): void {
    if (!this.nom || !this.prenom || !this.email) {
      this.error = 'All fields are required';
      return;
    }
    if (this.cartService.getCartItems().length === 0) {
      this.error = 'Your cart is empty';
      return;
    }

    const commande: CommandeRequest = {
      nom: this.nom,
      prenom: this.prenom,
      email: this.email,
      articleLigneCommandeDtoList: this.cartService.buildArticleCommandeList()
    };

    this.loading = true;
    this.error = '';

    this.commandeService.passerCommande(commande).subscribe({
      next: (res) => {
        // Only a real success (201) empties the cart.
        this.loading = false;
        this.cartService.clearCart();
        this.router.navigate(['/products']);
        alert(`Order placed ✅ (n° ${res.numCommande}, total ${res.total} MAD). A confirmation e-mail is on its way.`);
      },
      error: (err: HttpErrorResponse) => {
        // Any error: the order was NOT placed, so the cart is kept and the user is told why.
        this.loading = false;
        this.error = this.describe(err);
      }
    });
  }

  private describe(err: HttpErrorResponse): string {
    switch (err.status) {
      case 409: {
        const skuCodes: string[] = err.error?.skuCodes ?? [];
        const names = this.cartService.getCartItems()
          .filter(item => skuCodes.includes(item.product.id))
          .map(item => item.product.libelle);
        if (err.error?.title === 'Produit inconnu') {
          return `No longer sold: ${names.join(', ') || 'an item in your cart'}. Please remove it from your cart.`;
        }
        return names.length
          ? `Not enough stock for: ${names.join(', ')}. Lower the quantity or remove it from your cart.`
          : 'Some items are no longer in stock. Please review your cart.';
      }
      case 503:
        return 'The shop cannot confirm prices or stock right now. Your order was NOT placed, please try again in a moment.';
      case 400:
        return 'This order is not valid (empty cart or wrong quantity).';
      case 401:
        return 'Your session has expired. Please log in again.';
      case 0:
        return 'Cannot reach the server. Your order was NOT placed.';
      default:
        return 'Your order could not be placed. Please try again.';
    }
  }
}
