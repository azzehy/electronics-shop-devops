import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CommandeRequest } from '../models/commande';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class CommandeService {

  private baseUrl = environment.apiUrl;
  


  constructor(private http: HttpClient) {}

  passerCommande(commande: CommandeRequest): Observable<any> {
    
    return this.http.post(
      `${this.baseUrl}/SERVICE-COMMANDE/api/commande`,
      commande,
      { responseType: 'text' }
    );
  }
}
