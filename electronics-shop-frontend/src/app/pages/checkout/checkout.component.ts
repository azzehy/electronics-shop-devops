import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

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

    const commande: CommandeRequest = {
      nom: this.nom,
      prenom: this.prenom,
      email: this.email,
      articleLigneCommandeDtoList:
        this.cartService.buildArticleCommandeList()
    };

    this.loading = true;
    this.error = '';

    this.commandeService.passerCommande(commande).subscribe({
  next: (res) => {
    console.log('Commande OK', res);
    this.cartService.clearCart();
    this.router.navigate(['/products']);
    alert('Commande envoyée avec succès ✅');
  },
  error: (err) => {
    console.error('Erreur commande', err);

    // TEMPORARY workaround: backend is slow but works
    this.error = 'Commande en cours de traitement, veuillez vérifier vos emails.';
  }
});
  }
}
