import { useEffect, useState } from 'react';
import PaymentService from '../services/PaymentService';
import { StatusBadge } from './PaymentForm';

function AdminRefund() {

    const [payments, setPayments]   = useState([]);
    const [loading, setLoading]     = useState(true);
    const [error, setError]         = useState('');
    const [success, setSuccess]     = useState('');
    const [refunding, setRefunding] = useState(null); // id en cours

    useEffect(() => {
        loadPayments();
    }, []);

    const loadPayments = async () => {
        try {
            setLoading(true);
            setError('');
            const response = await PaymentService.getAllPayments();
            // On affiche uniquement les paiements remboursables
            setPayments(response.data.filter(p => p.status === 'SUCCESS'));
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Impossible de charger les paiements.'
            );
        } finally {
            setLoading(false);
        }
    };

    const handleRefund = async (payment) => {
        setError('');
        setSuccess('');

        try {
            setRefunding(payment.id);
            await PaymentService.refundPayment(payment.id);
            setSuccess(`Paiement #${payment.id} remboursé avec succès.`);
            await loadPayments();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                `Impossible de rembourser le paiement #${payment.id}.`
            );
        } finally {
            setRefunding(null);
        }
    };

    return (
        <div className="container py-5">

            {/* En-tête */}
            <div className="mb-4">
                <h2 className="fw-bold">
                    <i className="bi bi-arrow-counterclockwise me-2 text-warning"></i>
                    Remboursements — Administration
                </h2>
                <p className="text-muted mb-0">
                    Remboursez les paiements réussis. Cette action est irréversible.
                </p>
            </div>

            {/* Messages */}
            {success && (
                <div className="alert alert-success d-flex align-items-center gap-2">
                    <i className="bi bi-check-circle-fill"></i>
                    {success}
                </div>
            )}
            {error && (
                <div className="alert alert-danger d-flex align-items-center gap-2">
                    <i className="bi bi-exclamation-triangle-fill"></i>
                    {error}
                </div>
            )}

            {/* Tableau */}
            <div className="card border-0 shadow-sm">
                <div className="card-body">

                    <div className="d-flex justify-content-between align-items-center mb-4">
                        <h5 className="fw-bold mb-0">Paiements remboursables</h5>
                        <button
                            className="btn btn-outline-secondary btn-sm"
                            onClick={loadPayments}
                            disabled={loading}
                        >
                            <i className="bi bi-arrow-clockwise me-1"></i>
                            Actualiser
                        </button>
                    </div>

                    {loading ? (
                        <div className="text-center py-5">
                            <div className="spinner-border text-primary" role="status"></div>
                            <p className="text-muted mt-3">Chargement...</p>
                        </div>
                    ) : (
                        <div className="table-responsive">
                            <table className="table table-hover align-middle">
                                <thead className="table-dark">
                                    <tr>
                                        <th>ID Paiement</th>
                                        <th>Réservation</th>
                                        <th>Utilisateur</th>
                                        <th>Montant</th>
                                        <th>Statut</th>
                                        <th>Date</th>
                                        <th className="text-center">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {payments.length === 0 ? (
                                        <tr>
                                            <td colSpan="7" className="text-center text-muted py-4">
                                                Aucun paiement remboursable.
                                            </td>
                                        </tr>
                                    ) : (
                                        payments.map(p => (
                                            <tr key={p.id}>
                                                <td><strong>#{p.id}</strong></td>
                                                <td>#{p.bookingId}</td>
                                                <td>#{p.userId}</td>
                                                <td><strong>{p.amount} {p.currency}</strong></td>
                                                <td><StatusBadge status={p.status} /></td>
                                                <td className="text-muted small">
                                                    {p.createdAt
                                                        ? new Date(p.createdAt).toLocaleString('fr-FR')
                                                        : '—'
                                                    }
                                                </td>
                                                <td className="text-center">
                                                    <button
                                                        className="btn btn-outline-warning btn-sm"
                                                        onClick={() => handleRefund(p)}
                                                        disabled={refunding === p.id}
                                                    >
                                                        {refunding === p.id ? (
                                                            <>
                                                                <span className="spinner-border spinner-border-sm me-1"></span>
                                                                Remboursement...
                                                            </>
                                                        ) : (
                                                            <>
                                                                <i className="bi bi-arrow-counterclockwise me-1"></i>
                                                                Rembourser
                                                            </>
                                                        )}
                                                    </button>
                                                </td>
                                            </tr>
                                        ))
                                    )}
                                </tbody>
                            </table>
                        </div>
                    )}

                </div>
            </div>

        </div>
    );
}

export default AdminRefund;
