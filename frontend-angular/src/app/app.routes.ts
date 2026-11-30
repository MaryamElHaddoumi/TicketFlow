import { Routes } from '@angular/router';
import { CustomerList } from './components/customer-list/customer-list';
import { AddCustomer } from './components/add-customer/add-customer';
import { EditCustomer } from './components/edit-customer/edit-customer';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'customers',
    pathMatch: 'full'
  },
  {
    path: 'customers/add',
    component: AddCustomer
  },
  {
    path: 'customers/edit/:id',
    component: EditCustomer
  },
  {
    path: 'customers',
    component: CustomerList
  }
];
