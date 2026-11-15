import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Produit } from '../models/product';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ProductService {

  private baseUrl = environment.apiUrl;
  

  constructor(private http: HttpClient) {}


  getProducts(): Observable<Produit[]> {
    

    return this.http.get<Produit[]>(
      `${this.baseUrl}/PRODUIT/api/produit`,
    );
  }

  getProductById(id: string): Observable<Produit> {
    return this.http.get<Produit>(
      `${this.baseUrl}/PRODUIT/api/produit/${id}`
    );
  }
}
