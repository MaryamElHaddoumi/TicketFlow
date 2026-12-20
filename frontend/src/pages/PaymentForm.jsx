import { useEffect, useState } from 'react';
import PaymentService from '../services/PaymentService';

// Statut badge helper
function StatusBadge({ status }) {
    const map = {
        SUCCESS:  { cls: 'bg-success', label: 'Réussi',    icon: 'bi-check-circle-fill' },
        PENDING:  { cls: 'bg-warning text-dark', label: 'En attente', icon: 'bi-clock-fill' },
        FAILED:   { cls: 'bg-danger',  label: 'Refusé',    icon: 'bi-x-circle-fill' },
        REFUNDED: { cls: 'bg-secondary', label: 'Remboursé', icon: 'bi-arrow-counterclockwise' },
    };
    const s = map[status] ?? { cls: 'bg-light text-dark', label: status, icon: 'bi-question-circle' };
    return (
        <span className={`badge ${s.cls} d-inline-flex align-items-center gap-1`}>
            <i className={`bi ${s.icon}`}></i>
            {s.label}
        </span>
    );
}

function PaymentForm() {

    const [form, setForm] = useState({
        bookingId: '',
        userId: '',
        amount: '',
        currency: 'EUR',
        idempotencyKey: '',
    });

    // Pré-remplir depuis la query string (?bookingId=X&amount=Y)
    useEffect(() => {
        const params = new URLSearchParams(window.location.search);
        const bid = params.get('bookingId');
        const amt = params.get('amount');
        if (bid || amt) {
            setForm(f => ({
                ...f,
                bookingId: bid ?? f.bookingId,
                amount:    amt ?? f.amount,
                idempotencyKey: bid ? `pay-booking-${bid}-${Date.now()}` : f.idempotencyKey,
            }));
        }
    }, []);

    const [result, setResult]   = useState(null);
    const [error, setError]     = useState('');
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        setForm({ ...form, [e.target.name]: e.target.value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError('');
        setResult(null);

        try {
            setLoading(true);
            const payload = {
                bookingId:      Number(form.bookingId),
                userId:         Number(form.userId),
                amount:         parseFloat(form.amount),
                currency:       form.currency,
                idempotencyKey: form.idempotencyKey || undefined,
            };
            const response = await PaymentService.initiatePayment(payload);
            setResult(response.data);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                err.response?.data?.error ||
                'Erreur lors du paiement.'
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="container py-5">

            <div className="row justify-content-center">
                <div className="col-12 col-md-8 col-lg-6">

                    {/* En-tête */}
                    <div className="mb-4">
                        <h2 className="fw-bold">
                            <i className="bi bi-credit-card me-2 text-primary"></i>
                            Paiement simulé
                        </h2>
                        <p className="text-muted mb-0">
                            Initiez un paiement pour une réservation TicketFlow.
                        </p>
                    </div>

                    {/* Formulaire */}
                    <div className="card border-0 shadow-sm">
                        <div className="card-body p-4">

                            {error && (
                                <div className="alert alert-danger d-flex align-items-center gap-2">
                                    <i className="bi bi-exclamation-triangle-fill"></i>
                                    {error}
                                </div>
                            )}

                            <form onSubmit={handleSubmit}>

                                <div className="mb-3">
                                    <label className="form-label">ID Réservation</label>
                                    <input
                                        type="number"
                                        name="bookingId"
                                        className="form-control"
                                        placeholder="ex. 42"
                                        value={form.bookingId}
                                        onChange={handleChange}
                                        required
                                        min="1"
                                    />
                                </div>

                                <div className="mb-3">
                                    <label className="form-label">ID Utilisateur</label>
                                    <input
                                        type="number"
                                        name="userId"
                                        className="form-control"
                                        placeholder="ex. 7"
                                        value={form.userId}
                                        onChange={handleChange}
                                        required
                                        min="1"
                                    />
                                </div>

                                <div className="row g-3 mb-3">
                                    <div className="col-8">
                                        <label className="form-label">Montant</label>
                                        <input
                                            type="number"
                                            name="amount"
                                            className="form-control"
                                            placeholder="ex. 59.90"
                                            value={form.amount}
                                            onChange={handleChange}
                                            required
                                            min="0.01"
                                            step="0.01"
                                        />
                                    </div>
                                    <div className="col-4">
                                        <label className="form-label">Devise</label>
                                        <select
                                            name="currency"
                                            className="form-select"
                                            value={form.currency}
                                            onChange={handleChange}
                                        >
                                            <option value="EUR">EUR</option>
                                            <option value="USD">USD</option>
                                            <option value="GBP">GBP</option>
                                        </select>
                                    </div>
                                </div>

                                <div className="mb-4">
                                    <label className="form-label">
                                        Clé d'idempotence
                                        <span className="text-muted fw-normal ms-1">(optionnel)</span>
                                    </label>
                                    <input
                                        type="text"
                                        name="idempotencyKey"
                                        className="form-control"
                                        placeholder="ex. pay-booking-42-attempt-1"
                                        value={form.idempotencyKey}
                                        onChange={handleChange}
                                    />
                                    <div className="form-text">
                                        Renseigner cette clé évite les doubles paiements en cas de retry.
                                    </div>
                                </div>

                                <button
                                    type="submit"
                                    className="btn btn-primary w-100"
                                    disabled={loading}
                                >
                                    {loading
                                        ? <><span className="spinner-border spinner-border-sm me-2"></span>Traitement...</>
                                        : <><i className="bi bi-send-fill me-2"></i>Payer</>
                                    }
                                </button>

                            </form>

                        </div>
                    </div>

                    {/* Résultat */}
                    {result && (
                        <div className="card border-0 shadow-sm mt-4">
                            <div className="card-body p-4">
                                <h5 className="fw-bold mb-3">
                                    <i className="bi bi-receipt me-2 text-success"></i>
                                    Résultat du paiement
                                </h5>

                                <table className="table table-sm mb-0">
                                    <tbody>
                                        <tr>
                                            <td className="text-muted" style={{ width: '45%' }}>ID Paiement</td>
                                            <td><strong>#{result.id}</strong></td>
                                        </tr>
                                        <tr>
                                            <td className="text-muted">Statut</td>
                                            <td><StatusBadge status={result.status} /></td>
                                        </tr>
                                        <tr>
                                            <td className="text-muted">Montant</td>
                                            <td><strong>{result.amount} {result.currency}</strong></td>
                                        </tr>
                                        <tr>
                                            <td className="text-muted">Réservation</td>
                                            <td>#{result.bookingId}</td>
                                        </tr>
                                        {result.transactionId && (
                                            <tr>
                                                <td className="text-muted">Transaction</td>
                                                <td><code>{result.transactionId}</code></td>
                                            </tr>
                                        )}
                                        {result.message && (
                                            <tr>
                                                <td className="text-muted">Message</td>
                                                <td>{result.message}</td>
                                            </tr>
                                        )}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    )}

                </div>
            </div>

        </div>
    );
}

export { StatusBadge };
export default PaymentForm;
