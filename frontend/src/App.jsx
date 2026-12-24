import CustomerList from './pages/CustomerList';
import Bookings from './pages/Bookings';
import './App.css';

function App() {
  const bookings = window.location.pathname === '/bookings';

  return (
      <>
        <nav className="navbar navbar-dark bg-dark px-4 py-3">
                <span className="navbar-brand fw-bold">
                    <i className="bi bi-ticket-perforated me-2"></i>
                    TicketFlow
                </span>
                <a className="btn btn-outline-light" href={bookings ? '/' : '/bookings'}>
                  {bookings ? 'Clients' : 'Réservations'}
                </a>
        </nav>

        {bookings ? <Bookings /> : <CustomerList />}
      </>
  );
}

export default App;
