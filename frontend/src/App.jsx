import { BrowserRouter, Routes, Route, NavLink } from 'react-router-dom';
import CustomerList   from './pages/CustomerList';
import EventCatalog   from './pages/EventCatalog';
import EventDetail    from './pages/EventDetail';
import PaymentForm    from './pages/PaymentForm';
import PaymentHistory from './pages/PaymentHistory';
import AdminRefund    from './pages/AdminRefund';
import MyBookings     from './pages/MyBookings';
import Bookings       from './pages/Bookings';
import MyTickets      from './pages/MyTickets';
import './App.css';

function App() {
    return (
        <BrowserRouter>

            <nav className="navbar navbar-expand-lg navbar-dark bg-dark px-4 py-3">

                <span className="navbar-brand fw-bold">
                    <i className="bi bi-ticket-perforated me-2"></i>
                    TicketFlow
                </span>

                <button
                    className="navbar-toggler"
                    type="button"
                    data-bs-toggle="collapse"
                    data-bs-target="#navMenu"
                >
                    <span className="navbar-toggler-icon"></span>
                </button>

                <div className="collapse navbar-collapse" id="navMenu">
                    <ul className="navbar-nav ms-auto gap-1">

                        <li className="nav-item">
                            <NavLink to="/events" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-calendar-event me-1"></i>Événements
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/my-bookings" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-ticket me-1"></i>Mes réservations
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/bookings" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-ticket-perforated me-1"></i>Booking
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/my-tickets" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-ticket-detailed me-1"></i>Billets
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/pay" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-credit-card me-1"></i>Paiement
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/payments" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-clock-history me-1"></i>Historique
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/" end className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-people me-1"></i>Clients
                            </NavLink>
                        </li>

                        <li className="nav-item">
                            <NavLink to="/admin/refund" className={({ isActive }) =>
                                'nav-link px-3 py-2 rounded' + (isActive ? ' active fw-semibold' : '')}>
                                <i className="bi bi-arrow-counterclockwise me-1"></i>Remboursements
                            </NavLink>
                        </li>

                    </ul>
                </div>

            </nav>

            <Routes>
                <Route path="/"                element={<CustomerList />}  />
                <Route path="/events"          element={<EventCatalog />}  />
                <Route path="/events/:id"      element={<EventDetail />}   />
                <Route path="/my-bookings"     element={<MyBookings />}    />
                <Route path="/bookings"        element={<Bookings />}      />
                <Route path="/my-tickets"      element={<MyTickets />}     />
                <Route path="/pay"             element={<PaymentForm />}   />
                <Route path="/payments"        element={<PaymentHistory />} />
                <Route path="/admin/refund"    element={<AdminRefund />}   />
            </Routes>

        </BrowserRouter>
    );
}

export default App;
