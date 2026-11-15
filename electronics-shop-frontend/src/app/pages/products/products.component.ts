import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ProductService } from '../../core/services/product.service';
import { CartService } from '../../core/services/cart.service';
import { Produit } from '../../core/models/product';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './products.component.html',
  styleUrl: './products.component.css'
})
export class ProductsComponent implements OnInit {

  products: Produit[] = [];
  loading = true;
  error = '';

  constructor(
    private productService: ProductService,
    private cartService: CartService
  ) {}

  ngOnInit(): void {
  console.log('ProductsComponent INIT');

  this.productService.getProducts().subscribe({
    next: (data) => {
      console.log('Products received:', data);
      this.products = data;
      this.loading = false;
    },
    error: (err) => {
      console.error('Error loading products:', err);
      this.error = 'Failed to load products';
      this.loading = false;
    }
  });
}


  addToCart(product: Produit): void {
    this.cartService.addToCart(product);
    alert(`${product.libelle} added to cart`);
  }
}
