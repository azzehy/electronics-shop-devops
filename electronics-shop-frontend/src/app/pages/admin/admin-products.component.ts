import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProductService } from '../../core/services/product.service';
import { Produit } from '../../core/models/product';

interface ProductForm {
  libelle: string;
  description: string;
  prix: number | null;
}

@Component({
  selector: 'app-admin-products',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-products.component.html'
})
export class AdminProductsComponent implements OnInit {

  products: Produit[] = [];
  loading = true;
  message = '';
  error = '';

  // "Add product" form
  form: ProductForm = { libelle: '', description: '', prix: null };
  image: File | null = null;
  saving = false;

  // Inline edit: id of the product being edited + its draft values
  editingId: string | null = null;
  draft: ProductForm = { libelle: '', description: '', prix: null };

  constructor(private productService: ProductService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.productService.getProducts().subscribe({
      next: (data) => { this.products = data; this.loading = false; },
      error: () => { this.error = 'Could not load products'; this.loading = false; }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.image = input.files && input.files.length ? input.files[0] : null;
  }

  create(fileInput: HTMLInputElement): void {
    if (!this.isValid(this.form)) {
      this.error = 'Name, description and a price greater than 0 are required';
      return;
    }
    this.saving = true;
    this.clearMessages();

    this.productService
      .createProduct(this.form.libelle.trim(), this.form.description.trim(), this.form.prix!, this.image)
      .subscribe({
        next: () => {
          this.message = `"${this.form.libelle}" added`;
          this.form = { libelle: '', description: '', prix: null };
          this.image = null;
          fileInput.value = '';
          this.saving = false;
          this.load();
        },
        error: (err) => { this.error = this.describe(err, 'Could not add the product'); this.saving = false; }
      });
  }

  startEdit(p: Produit): void {
    this.editingId = p.id;
    this.draft = { libelle: p.libelle, description: p.description, prix: p.prix };
    this.clearMessages();
  }

  cancelEdit(): void {
    this.editingId = null;
  }

  saveEdit(p: Produit): void {
    if (!this.isValid(this.draft)) {
      this.error = 'Name, description and a price greater than 0 are required';
      return;
    }
    this.productService
      .updateProduct(p.id, { libelle: this.draft.libelle.trim(), description: this.draft.description.trim(), prix: this.draft.prix! })
      .subscribe({
        next: () => { this.message = 'Product updated'; this.editingId = null; this.load(); },
        error: (err) => this.error = this.describe(err, 'Could not update the product')
      });
  }

  remove(p: Produit): void {
    if (!confirm(`Delete "${p.libelle}"? This cannot be undone.`)) {
      return;
    }
    this.clearMessages();
    this.productService.deleteProduct(p.id).subscribe({
      next: () => { this.message = `"${p.libelle}" deleted`; this.load(); },
      error: (err) => this.error = this.describe(err, 'Could not delete the product')
    });
  }

  private isValid(f: ProductForm): boolean {
    return !!f.libelle?.trim() && !!f.description?.trim() && f.prix !== null && f.prix > 0;
  }

  private describe(err: any, fallback: string): string {
    if (err.status === 403) return 'Only admins can do this';
    if (err.status === 0) return 'Cannot reach the server';
    return err.error?.message || fallback;
  }

  private clearMessages(): void {
    this.message = '';
    this.error = '';
  }
}
