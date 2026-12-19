import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CommandeReponse, CommandeRequest } from '../models/commande';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class CommandeService {

  private baseUrl = environment.apiUrl;

  constructor(private http: HttpClient) {}

  /**
   * 201 + order number on success. Errors arrive as real HTTP errors:
   * 409 = not enough stock (body.skuCodes lists the products), 503 = stock check unavailable,
   * 400 = invalid order.
   */
  passerCommande(commande: CommandeRequest): Observable<CommandeReponse> {
    return this.http.post<CommandeReponse>(`${this.baseUrl}/SERVICE-COMMANDE/api/commande`, commande);
  }
}
