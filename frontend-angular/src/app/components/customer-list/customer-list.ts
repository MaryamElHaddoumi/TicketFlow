import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Customer } from '../../models/customer';
import { CustomerService } from '../../services/customer.service';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-customer-list',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './customer-list.html',
  styleUrl: './customer-list.css'
})
export class CustomerList implements OnInit {

  private customerService = inject(CustomerService);

  customers = signal<Customer[]>([]);
  searchTerm = '';
  successMessage = signal('');
  errorMessage = signal('');

  ngOnInit(): void {
    this.loadCustomers();
  }

  loadCustomers(): void {
    this.customerService.getCustomers().subscribe({
      next: (data) => {
        this.customers.set(data);
      },
      error: () => {
        this.errorMessage.set('Impossible de charger les clients.');
      }
    });
  }

  get filteredCustomers(): Customer[] {
    const search = this.searchTerm.toLowerCase().trim();

    return this.customers().filter(customer =>
      `${customer.firstName} ${customer.lastName} ${customer.email}`
        .toLowerCase()
        .includes(search)
    );
  }

  deleteCustomer(id: number | undefined): void {

    if (id === undefined) return;

    if (confirm('Voulez-vous vraiment supprimer ce client ?')) {

      this.customerService.deleteCustomer(id).subscribe({
        next: () => {
          this.successMessage.set('Client supprimé avec succès.');
          this.errorMessage.set('');
          this.loadCustomers();
        },
        error: () => {
          this.errorMessage.set('Erreur lors de la suppression.');
        }
      });

    }
  }
}
