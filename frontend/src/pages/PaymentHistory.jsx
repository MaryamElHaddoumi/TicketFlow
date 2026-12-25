import { useEffect, useState } from 'react';
import PaymentService from '../services/PaymentService';
import { StatusBadge } from './PaymentForm';

function PaymentHistory() {

    const [payments, setPayments]   = useState([]);
    const [loading, setLoading]     = useState(true);
    const [error, setError]         = useState('');
    const [search, setSearch]       = useState('');
    const [filterStatus, setFilter] = useState('ALL');

    useEffect(() => {
        loadPayments();
    }, []);

    const loadPayments = async () => {
        try {
            setLoading(true);
            setError('');
            const response = await PaymentService.getAllPayments();
            setPayments(response.data);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Impossible de charger les paiements.'
            );
        } finally {
            setLoading(false);
        }
    };

    const filtered = payments.filter(p => {
        const matchStatus = filterStatus === 'ALL' || p.status === filterStatus;
        const matchSearch = search === '' ||
            String(p.id).includes(search) ||
            String(p.bookingId).includes(search) ||
            String(p.userId).includes(search) ||
            (p.transactionId || '').toLowerCase().includes(search.toLowerCase());
        return matchStatus && matchSearch;
    });

    const stats = {
        total:    payments.length,
        success:  payments.filter(p => p.status === 'SUCCESS').length,
        pending:  payments.filter(p => p.status === 'PENDING').length,
        failed:   payments.filter(p => p.status === 'FAILED').length,
        refunded: payments.filter(p => p.status === 'REFUNDED').length,
    };

    return (
        <div className="container py-5">

            {/* En-tête */}
            <div className="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
                <div>
                    <h2 className="fw-bold">
                        <i className="bi bi-clock-history me-2 text-primary"></i>
                        Historique des paiements
                    </h2>
                    <p className="text-muted mb-0">
                        Consultez tous les paiements de la plateforme TicketFlow.
                    </p>
                </div>
                <button className="btn btn-outline-primary" onClick={loadPayments} disabled={loading}>
                    <i className="bi bi-arrow-clockwise me-1"></i>
                    Actualiser
                </button>
            </div>

            {/* Stats */}
            <div className="row g-3 mb-4">
                {[
                    { label: 'Total',      value: stats.total,    icon: 'bi-credit-card',               color: 'text-primary' },
                    { label: 'Réussis',    value: stats.success,  icon: 'bi-check-circle-fill',         color: 'text-success' },
                    { label: 'En attente', value: stats.pending,  icon: 'bi-clock-fill',                color: 'text-warning' },
                    { label: 'Refusés',    value: stats.failed,   icon: 'bi-x-circle-fill',             color: 'text-danger'  },
                    { label: 'Remboursés', value: stats.refunded, icon: 'bi-arrow-counterclockwise',    color: 'text-secondary' },
                ].map(stat => (
                    <div key={stat.label} className="col-6 col-md-4 col-lg-2">
                        <div className="card border-0 shadow-sm h-100">
                            <div className="card-body text-center py-3">
                                <i className={`bi ${stat.icon} ${stat.color} fs-4`}></i>
                                <div className="fw-bold fs-4 mt-1">{stat.value}</div>
                                <div className="text-muted small">{stat.label}</div>
                            </div>
                        </div>
                    </div>
                ))}
            </div>

            {/* Messages */}
            {error && (
                <div className="alert alert-danger d-flex align-items-center gap-2">
                    <i className="bi bi-exclamation-triangle-fill"></i>
                    {error}
                </div>
            )}

            {/* Tableau */}
            <div className="card border-0 shadow-sm">
                <div className="card-body">

                    {/* Filtres */}
                    <div className="d-flex flex-wrap gap-3 align-items-center mb-4">
                        <h5 className="fw-bold mb-0 me-auto">Liste des paiements</h5>

                        <select
                            className="form-select"
                            style={{ maxWidth: '160px' }}
                            value={filterStatus}
                            onChange={e => setFilter(e.target.value)}
                        >
                            <option value="ALL">Tous les statuts</option>
                            <option value="SUCCESS">Réussis</option>
                            <option value="PENDING">En attente</option>
                            <option value="FAILED">Refusés</option>
                            <option value="REFUNDED">Remboursés</option>
                        </select>

                        <input
                            type="text"
                            className="form-control"
                            style={{ maxWidth: '260px' }}
                            placeholder="Rechercher ID, réservation, transaction..."
                            value={search}
                            onChange={e => setSearch(e.target.value)}
                        />
                    </div>

                    {loading ? (
                        <div className="text-center py-5">
                            <div className="spinner-border text-primary" role="status"></div>
                            <p className="text-muted mt-3">Chargement des paiements...</p>
                        </div>
                    ) : (
                        <div className="table-responsive">
                            <table className="table table-hover align-middle">
                                <thead className="table-dark">
                                    <tr>
                                        <th>ID</th>
                                        <th>Réservation</th>
                                        <th>Utilisateur</th>
                                        <th>Montant</th>
                                        <th>Statut</th>
                                        <th>Transaction</th>
                                        <th>Date</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {filtered.length === 0 ? (
                                        <tr>
                                            <td colSpan="7" className="text-center text-muted py-4">
                                                Aucun paiement trouvé.
                                            </td>
                                        </tr>
                                    ) : (
                                        filtered.map(p => (
                                            <tr key={p.id}>
                                                <td><strong>#{p.id}</strong></td>
                                                <td>#{p.bookingId}</td>
                                                <td>#{p.userId}</td>
                                                <td><strong>{p.amount} {p.currency}</strong></td>
                                                <td><StatusBadge status={p.status} /></td>
                                                <td>
                                                    {p.transactionId
                                                        ? <code className="small">{p.transactionId}</code>
                                                        : <span className="text-muted">—</span>
                                                    }
                                                </td>
                                                <td className="text-muted small">
                                                    {p.createdAt
                                                        ? new Date(p.createdAt).toLocaleString('fr-FR')
                                                        : '—'
                                                    }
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

export default PaymentHistory;
