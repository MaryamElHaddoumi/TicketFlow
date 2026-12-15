import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Customer } from '../../models/customer';
import { CustomerService } from '../../services/customer.service';

@Component({
  selector: 'app-edit-customer',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './edit-customer.html',
  styleUrl: './edit-customer.css'
})
export class EditCustomer implements OnInit {

  private customerService = inject(CustomerService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  id!: number;

  errorMessage = signal('');
  loading = signal(true);
  saving = signal(false);

  customer = signal<Customer>({
    firstName: '',
    lastName: '',
    email: '',
    phone: ''
  });

  ngOnInit(): void {

    this.id = Number(this.route.snapshot.paramMap.get('id'));

    if (!Number.isInteger(this.id) || this.id <= 0) {
      this.errorMessage.set('Identifiant invalide.');
      return;
    }

    this.customerService.getCustomerById(this.id).subscribe({
      next: (data) => {
        this.customer.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set(
          'Impossible de récupérer les informations du client.'
        );
      }
    });
  }

  updateCustomer(): void {

    if (this.loading() || this.saving()) return;

    this.saving.set(true);
    this.errorMessage.set('');

    this.customerService
      .updateCustomer(this.id, this.customer())
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.router.navigate(['/customers']);
        },
        error: () => {
          this.saving.set(false);
          this.errorMessage.set(
            'Erreur lors de la modification du client.'
          );
        }
      });
  }
}
