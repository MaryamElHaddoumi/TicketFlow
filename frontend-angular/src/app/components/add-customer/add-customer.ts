import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Customer } from '../../models/customer';
import { CustomerService } from '../../services/customer.service';

@Component({
  selector: 'app-add-customer',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './add-customer.html',
  styleUrl: './add-customer.css'
})
export class AddCustomer {

  private customerService = inject(CustomerService);
  private router = inject(Router);

  errorMessage = signal('');
  saving = signal(false);

  customer: Customer = {
    firstName: '',
    lastName: '',
    email: '',
    phone: ''
  };

  saveCustomer(): void {

    if (this.saving()) return;

    this.saving.set(true);
    this.errorMessage.set('');

    this.customerService.addCustomer(this.customer).subscribe({
      next: () => {
        this.saving.set(false);
        this.router.navigate(['/customers']);
      },
      error: () => {
        this.saving.set(false);
        this.errorMessage.set(
          'Erreur lors de l’ajout du client.'
        );
      }
    });
  }
}
