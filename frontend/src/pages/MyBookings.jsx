import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import BookingService from '../services/BookingService';

function StatusBadge({ status }) {
    const map = {
        PENDING_PAYMENT: { cls: 'bg-warning text-dark', label: 'En attente de paiement' },
        CONFIRMED:       { cls: 'bg-success',           label: 'Confirmée' },
        CANCELLED:       { cls: 'bg-danger',            label: 'Annulée' },
        EXPIRED:         { cls: 'bg-secondary',         label: 'Expirée' },
    };
    const s = map[status] ?? { cls: 'bg-light text-dark', label: status };
    return <span className={`badge ${s.cls}`}>{s.label}</span>;
}

function MyBookings() {
    const navigate = useNavigate();

    const [customerId, setCustomerId] = useState('');
    const [input, setInput]           = useState('');
    const [bookings, setBookings]     = useState([]);
    const [loading, setLoading]       = useState(false);
    const [error, setError]           = useState('');
    const [success, setSuccess]       = useState('');
    const [cancelling, setCancelling] = useState(null);

    const load = async (cid) => {
        try {
            setLoading(true);
            setError('');
            const res = await BookingService.getMyBookings(cid);
            setBookings(res.data);
            setCustomerId(cid);
        } catch {
            setError('Impossible de charger vos réservations.');
        } finally {
            setLoading(false);
        }
    };

    const handleSubmit = (e) => { e.preventDefault(); load(input); };

    const handleCancel = async (id) => {
        setError('');
        setSuccess('');
        try {
            setCancelling(id);
            await BookingService.cancelBooking(id);
            setSuccess(`Réservation #${id} annulée.`);
            await load(customerId);
        } catch (err) {
            setError(err.response?.data?.message || 'Impossible d\'annuler la réservation.');
        } finally {
            setCancelling(null);
        }
    };

    return (
        <div className="container py-5">

            <div className="mb-4">
                <h2 className="fw-bold">
                    <i className="bi bi-person-lines-fill me-2 text-primary"></i>
                    Mes réservations
                </h2>
                <p className="text-muted mb-0">Consultez et gérez vos réservations.</p>
            </div>

            {/* Identification cliente */}
            <div className="card border-0 shadow-sm mb-4">
                <div className="card-body">
                    <form onSubmit={handleSubmit} className="d-flex gap-3">
                        <input type="number" className="form-control" style={{ maxWidth: '240px' }}
                            placeholder="Votre ID client"
                            value={input} onChange={e => setInput(e.target.value)}
                            required min="1" />
                        <button type="submit" className="btn btn-primary">
                            <i className="bi bi-search me-1"></i>Voir mes réservations
                        </button>
                    </form>
                </div>
            </div>

            {success && <div className="alert alert-success"><i className="bi bi-check-circle-fill me-2"></i>{success}</div>}
            {error   && <div className="alert alert-danger">{error}</div>}

            {loading ? (
                <div className="text-center py-4">
                    <div className="spinner-border text-primary"></div>
                </div>
            ) : bookings.length === 0 && customerId ? (
                <div className="text-center py-4 text-muted">
                    <i className="bi bi-inbox fs-1"></i>
                    <p className="mt-3">Aucune réservation trouvée pour le client #{customerId}.</p>
                    <button className="btn btn-primary" onClick={() => navigate('/events')}>
                        Découvrir des événements
                    </button>
                </div>
            ) : bookings.length > 0 ? (
                <div className="card border-0 shadow-sm">
                    <div className="card-body">
                        <div className="table-responsive">
                            <table className="table table-hover align-middle">
                                <thead className="table-dark">
                                    <tr>
                                        <th>ID</th>
                                        <th>Événement</th>
                                        <th>Places</th>
                                        <th>Total</th>
                                        <th>Statut</th>
                                        <th>Expiration</th>
                                        <th className="text-center">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {bookings.map(b => (
                                        <tr key={b.id}>
                                            <td><strong>#{b.id}</strong></td>
                                            <td>Événement #{b.eventId}</td>
                                            <td>{b.quantity}</td>
                                            <td><strong>{b.totalPrice} €</strong></td>
                                            <td><StatusBadge status={b.status} /></td>
                                            <td className="text-muted small">
                                                {b.expiresAt
                                                    ? new Date(b.expiresAt).toLocaleString('fr-FR')
                                                    : '—'}
                                            </td>
                                            <td className="text-center">
                                                <div className="d-flex justify-content-center gap-2">
                                                    {b.status === 'PENDING_PAYMENT' && (
                                                        <button className="btn btn-primary btn-sm"
                                                            onClick={() => navigate(`/pay?bookingId=${b.id}&amount=${b.totalPrice}`)}>
                                                            <i className="bi bi-credit-card me-1"></i>Payer
                                                        </button>
                                                    )}
                                                    {(b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED') && (
                                                        <button className="btn btn-outline-danger btn-sm"
                                                            onClick={() => handleCancel(b.id)}
                                                            disabled={cancelling === b.id}>
                                                            {cancelling === b.id
                                                                ? <span className="spinner-border spinner-border-sm"></span>
                                                                : <><i className="bi bi-x-circle me-1"></i>Annuler</>
                                                            }
                                                        </button>
                                                    )}
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            ) : null}
        </div>
    );
}

export default MyBookings;
