import { Routes } from '@angular/router';
import { CustomerList } from './components/customer-list/customer-list';
import { AddCustomer } from './components/add-customer/add-customer';
import { EditCustomer } from './components/edit-customer/edit-customer';
import { Portal } from './portal/portal';
import { adminOnly, signedIn } from './core/auth.guard';

export const routes: Routes = [
  { path: '', component: Portal, data: { view: 'home' }, pathMatch: 'full' },
  { path: 'connexion', component: Portal, data: { view: 'login' } },
  { path: 'events', component: Portal, data: { view: 'events' } },
  { path: 'events/:id', component: Portal, data: { view: 'detail' } },
  { path: 'my-bookings', component: Portal, canActivate: [signedIn], data: { view: 'bookings' } },
  { path: 'my-tickets', component: Portal, canActivate: [signedIn], data: { view: 'tickets' } },
  { path: 'payments', component: Portal, canActivate: [signedIn], data: { view: 'payments' } },
  { path: 'notifications', component: Portal, canActivate: [signedIn], data: { view: 'notifications' } },
  { path: 'profile', component: Portal, canActivate: [signedIn], data: { view: 'profile' } },
  { path: 'admin', component: Portal, canActivate: [adminOnly], data: { view: 'dashboard' }, pathMatch: 'full' },
  { path: 'admin/events', component: Portal, canActivate: [adminOnly], data: { view: 'admin-events' } },
  { path: 'admin/bookings', component: Portal, canActivate: [adminOnly], data: { view: 'admin-bookings' } },
  { path: 'admin/payments', component: Portal, canActivate: [adminOnly], data: { view: 'admin-payments' } },
  { path: 'admin/tickets', component: Portal, canActivate: [adminOnly], data: { view: 'admin-tickets' } },
  { path: 'admin/notifications', component: Portal, canActivate: [adminOnly], data: { view: 'admin-notifications' } },
  { path: 'customers/add', component: AddCustomer, canActivate: [adminOnly] },
  { path: 'customers/edit/:id', component: EditCustomer, canActivate: [adminOnly] },
  { path: 'customers', component: CustomerList, canActivate: [adminOnly] },
  { path: 'admin/customers', redirectTo: 'customers' },
  { path: '**', redirectTo: '' }
];
