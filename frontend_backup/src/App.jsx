import CustomerList from './pages/CustomerList';
import './App.css';

function App() {

  return (
      <>
        <nav className="navbar navbar-dark bg-dark px-4 py-3">
                <span className="navbar-brand fw-bold">
                    <i className="bi bi-ticket-perforated me-2"></i>
                    TicketFlow
                </span>
        </nav>

        <CustomerList />
      </>
  );
}

export default App;