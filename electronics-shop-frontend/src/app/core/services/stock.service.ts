import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { StockInfo } from '../models/stock';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class StockService {

  private baseUrl = `${environment.apiUrl}/SERVICE-CATALOGUE/api/catalogue`;

  constructor(private http: HttpClient) {}

  /** Public: stock of the given products (unknown products come back as 0). */
  getStock(skuCodes: string[]): Observable<StockInfo[]> {
    if (skuCodes.length === 0) {
      return of([]);
    }
    const params = new HttpParams().appendAll({ skuCode: skuCodes });
    return this.http.get<StockInfo[]>(this.baseUrl, { params });
  }

  /** Admin only (the Gateway rejects it for other users). */
  setStock(skuCode: string, quantite: number): Observable<StockInfo> {
    return this.http.put<StockInfo>(`${this.baseUrl}/${encodeURIComponent(skuCode)}/stock`, { quantite });
  }
}
