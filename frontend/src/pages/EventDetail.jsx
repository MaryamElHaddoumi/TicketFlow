import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import EventService from '../services/EventService';
import BookingService from '../services/BookingService';

function EventDetail() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [event, setEvent]       = useState(null);
    const [loading, setLoading]   = useState(true);
    const [error, setError]       = useState('');
    const [success, setSuccess]   = useState('');

    const [quantity, setQuantity]     = useState(1);
    const [customerId, setCustomerId] = useState('');
    const [booking, setBooking]       = useState(null);
    const [bookingLoading, setBookingLoading] = useState(false);

    useEffect(() => {
        EventService.getEventById(id)
            .then(r => setEvent(r.data))
            .catch(() => setError('Événement introuvable.'))
            .finally(() => setLoading(false));
    }, [id]);

    const handleBook = async (e) => {
        e.preventDefault();
        setError(''); setSuccess(''); setBooking(null);
        try {
            setBookingLoading(true);
            const res = await BookingService.createBooking({
                customerId: Number(customerId),
                eventId: Number(id),
                quantity
            });
            setBooking(res.data);
            setSuccess('Réservation créée ! Procédez au paiement pour la confirmer.');
        } catch (err) {
            setError(err.response?.data?.message || 'Impossible de créer la réservation.');
        } finally {
            setBookingLoading(false);
        }
    };

    if (loading) return (
        <div className="text-center py-5">
            <div className="spinner-border text-primary"></div>
        </div>
    );

    if (error && !event) return (
        <div className="container py-5">
            <div className="alert alert-danger">{error}</div>
            <button className="btn btn-secondary" onClick={() => navigate('/events')}>
                ← Retour au catalogue
            </button>
        </div>
    );

    // Champs normalisés (event-service de ta copine utilise name/availableTickets)
    const title      = event.name   ?? event.title   ?? '—';
    const available  = event.availableTickets ?? event.availableSeats ?? 0;
    const dateStr    = event.eventDate ? new Date(event.eventDate).toLocaleString('fr-FR') : '—';

    return (
        <div className="container py-5">

            <button className="btn btn-link p-0 mb-4 text-secondary"
                onClick={() => navigate('/events')}>
                <i className="bi bi-arrow-left me-1"></i> Retour au catalogue
            </button>

            <div className="row g-4">

                {/* Fiche événement */}
                <div className="col-12 col-lg-7">
                    <div className="card border-0 shadow-sm">
                        <div className="card-body p-4">
                            <div className="d-flex gap-2 mb-3">
                                <span className="badge bg-light text-dark border">
                                    {event.location}
                                </span>
                                <span className="badge bg-success">Disponible</span>
                            </div>
                            <h2 className="fw-bold">{title}</h2>
                            {event.description && (
                                <p className="text-muted mt-3">{event.description}</p>
                            )}
                            <hr />
                            <div className="row g-3 mt-1">
                                <div className="col-6">
                                    <p className="mb-1 text-muted small">Date</p>
                                    <strong>{dateStr}</strong>
                                </div>
                                <div className="col-6">
                                    <p className="mb-1 text-muted small">Lieu</p>
                                    <strong>{event.location}</strong>
                                </div>
                                <div className="col-6">
                                    <p className="mb-1 text-muted small">Places disponibles</p>
                                    <strong className={available < 10 ? 'text-danger' : ''}>
                                        {available}
                                    </strong>
                                </div>
                                <div className="col-6">
                                    <p className="mb-1 text-muted small">Prix par billet</p>
                                    <strong className="text-primary fs-5">{event.price} €</strong>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Formulaire de réservation */}
                <div className="col-12 col-lg-5">
                    <div className="card border-0 shadow-sm">
                        <div className="card-body p-4">
                            <h5 className="fw-bold mb-4">
                                <i className="bi bi-ticket-perforated me-2 text-primary"></i>
                                Réserver des places
                            </h5>

                            {success && (
                                <div className="alert alert-success small">
                                    <i className="bi bi-check-circle-fill me-1"></i>{success}
                                </div>
                            )}
                            {error && <div className="alert alert-danger small">{error}</div>}

                            {booking ? (
                                <div>
                                    <table className="table table-sm">
                                        <tbody>
                                            <tr><td className="text-muted">Réservation</td><td><strong>#{booking.id}</strong></td></tr>
                                            <tr><td className="text-muted">Places</td><td>{booking.quantity}</td></tr>
                                            <tr><td className="text-muted">Total</td><td><strong>{booking.totalPrice} €</strong></td></tr>
                                            <tr><td className="text-muted">Statut</td><td><span className="badge bg-warning text-dark">{booking.status}</span></td></tr>
                                        </tbody>
                                    </table>
                                    <button className="btn btn-primary w-100"
                                        onClick={() => navigate(`/pay?bookingId=${booking.id}&amount=${booking.totalPrice}`)}>
                                        <i className="bi bi-credit-card me-2"></i>Procéder au paiement
                                    </button>
                                </div>
                            ) : (
                                <form onSubmit={handleBook}>
                                    <div className="mb-3">
                                        <label className="form-label">ID Client</label>
                                        <input type="number" className="form-control"
                                            placeholder="Votre ID client"
                                            value={customerId}
                                            onChange={e => setCustomerId(e.target.value)}
                                            required min="1" />
                                    </div>
                                    <div className="mb-4">
                                        <label className="form-label">Nombre de places</label>
                                        <input type="number" className="form-control"
                                            value={quantity}
                                            onChange={e => setQuantity(Number(e.target.value))}
                                            min="1" max={Math.min(10, available)} required />
                                        <div className="form-text">
                                            Total estimé : <strong>{(event.price * quantity).toFixed(2)} €</strong>
                                        </div>
                                    </div>
                                    <button type="submit" className="btn btn-primary w-100" disabled={bookingLoading}>
                                        {bookingLoading
                                            ? <><span className="spinner-border spinner-border-sm me-2"></span>Réservation...</>
                                            : <><i className="bi bi-check2-circle me-2"></i>Réserver</>
                                        }
                                    </button>
                                </form>
                            )}
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}

export default EventDetail;
