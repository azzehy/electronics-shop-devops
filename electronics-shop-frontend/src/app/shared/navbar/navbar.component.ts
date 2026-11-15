import { Component } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.css'
})
export class NavbarComponent {

  constructor(
    private router: Router,
    public auth: AuthService
  ) {}

  goToCart(): void {
    this.router.navigate(['/cart']);
  }

  logout(): void {
    this.auth.logout();
  }
}
