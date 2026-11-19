import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Produit } from '../models/product';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ProductService {

  private baseUrl = `${environment.apiUrl}/PRODUIT/api/produit`;

  constructor(private http: HttpClient) {}

  getProducts(): Observable<Produit[]> {
    return this.http.get<Produit[]>(this.baseUrl);
  }

  getProductById(id: string): Observable<Produit> {
    return this.http.get<Produit>(`${this.baseUrl}/${id}`);
  }

  // ----- Admin only (the Gateway rejects these for non-admin users) -----

  /** multipart/form-data, because the image file is uploaded with the product */
  createProduct(libelle: string, description: string, prix: number, image?: File | null): Observable<void> {
    const form = new FormData();
    form.append('libelle', libelle);
    form.append('description', description);
    form.append('prix', String(prix));
    if (image) {
      form.append('image', image);
    }
    return this.http.post<void>(this.baseUrl, form);
  }

  updateProduct(id: string, data: { libelle: string; description: string; prix: number }): Observable<Produit> {
    return this.http.put<Produit>(`${this.baseUrl}/${id}`, data);
  }

  deleteProduct(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
