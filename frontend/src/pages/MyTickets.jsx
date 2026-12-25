import { useState } from 'react';
import TicketService from '../services/TicketService';

function TicketStatusBadge({ status }) {
    const map = {
        VALID:     { cls: 'bg-success',           icon: 'bi-check-circle-fill', label: 'Valide' },
        USED:      { cls: 'bg-secondary',         icon: 'bi-check2-all',        label: 'Utilisé' },
        CANCELLED: { cls: 'bg-danger',            icon: 'bi-x-circle-fill',     label: 'Annulé' },
    };
    const s = map[status] ?? { cls: 'bg-light text-dark', icon: 'bi-question', label: status };
    return (
        <span className={`badge ${s.cls} d-inline-flex align-items-center gap-1`}>
            <i className={`bi ${s.icon}`}></i>{s.label}
        </span>
    );
}

function MyTickets() {
    const [customerId, setCustomerId] = useState('');
    const [input, setInput]           = useState('');
    const [tickets, setTickets]       = useState([]);
    const [loading, setLoading]       = useState(false);
    const [error, setError]           = useState('');

    // Recherche par code
    const [codeInput, setCodeInput]   = useState('');
    const [codeTicket, setCodeTicket] = useState(null);
    const [codeError, setCodeError]   = useState('');
    const [codeLoading, setCodeLoading] = useState(false);

    const loadByCustomer = async (e) => {
        e.preventDefault();
        setError(''); setTickets([]);
        try {
            setLoading(true);
            const res = await TicketService.getMyTickets(input);
            setTickets(res.data);
            setCustomerId(input);
        } catch {
            setError('Impossible de charger vos billets.');
        } finally {
            setLoading(false);
        }
    };

    const lookupByCode = async (e) => {
        e.preventDefault();
        setCodeError(''); setCodeTicket(null);
        try {
            setCodeLoading(true);
            const res = await TicketService.getTicketByCode(codeInput.trim());
            setCodeTicket(res.data);
        } catch {
            setCodeError('Billet introuvable pour ce code.');
        } finally {
            setCodeLoading(false);
        }
    };

    return (
        <div className="container py-5">

            <div className="mb-4">
                <h2 className="fw-bold">
                    <i className="bi bi-ticket-detailed me-2 text-primary"></i>
                    Mes billets
                </h2>
                <p className="text-muted mb-0">Consultez vos billets ou vérifiez un code.</p>
            </div>

            <div className="row g-4">

                {/* Mes billets par ID client */}
                <div className="col-12 col-lg-8">
                    <div className="card border-0 shadow-sm mb-4">
                        <div className="card-body">
                            <h5 className="fw-bold mb-3">Mes billets</h5>
                            <form onSubmit={loadByCustomer} className="d-flex gap-3 mb-4">
                                <input type="number" className="form-control" style={{ maxWidth: '240px' }}
                                    placeholder="Votre ID client"
                                    value={input} onChange={e => setInput(e.target.value)}
                                    required min="1" />
                                <button type="submit" className="btn btn-primary">
                                    <i className="bi bi-search me-1"></i>Afficher
                                </button>
                            </form>

                            {error && <div className="alert alert-danger">{error}</div>}

                            {loading ? (
                                <div className="text-center py-4">
                                    <div className="spinner-border text-primary"></div>
                                </div>
                            ) : tickets.length === 0 && customerId ? (
                                <p className="text-muted text-center py-3">
                                    Aucun billet pour le client #{customerId}.
                                </p>
                            ) : tickets.length > 0 ? (
                                <div className="row g-3">
                                    {tickets.map(t => (
                                        <div key={t.id} className="col-12 col-md-6">
                                            <div className="card border h-100">
                                                <div className="card-body">
                                                    <div className="d-flex justify-content-between mb-2">
                                                        <strong>Billet #{t.id}</strong>
                                                        <TicketStatusBadge status={t.status} />
                                                    </div>
                                                    <p className="mb-1 small text-muted">
                                                        Réservation #{t.bookingId} · Événement #{t.eventId}
                                                    </p>
                                                    <div className="bg-light rounded p-2 mt-2 text-center">
                                                        <code className="fs-6 fw-bold">{t.ticketCode}</code>
                                                    </div>
                                                    <p className="text-muted small mt-2 mb-0">
                                                        Émis le {new Date(t.issuedAt).toLocaleString('fr-FR')}
                                                    </p>
                                                </div>
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            ) : null}
                        </div>
                    </div>
                </div>

                {/* Vérification par code */}
                <div className="col-12 col-lg-4">
                    <div className="card border-0 shadow-sm">
                        <div className="card-body">
                            <h5 className="fw-bold mb-3">
                                <i className="bi bi-qr-code-scan me-2 text-primary"></i>
                                Vérifier un billet
                            </h5>
                            <form onSubmit={lookupByCode}>
                                <div className="mb-3">
                                    <input type="text" className="form-control"
                                        placeholder="Code du billet (UUID)"
                                        value={codeInput} onChange={e => setCodeInput(e.target.value)}
                                        required />
                                </div>
                                <button type="submit" className="btn btn-outline-primary w-100"
                                    disabled={codeLoading}>
                                    {codeLoading
                                        ? <span className="spinner-border spinner-border-sm"></span>
                                        : <><i className="bi bi-search me-1"></i>Vérifier</>
                                    }
                                </button>
                            </form>

                            {codeError && (
                                <div className="alert alert-danger mt-3 small">{codeError}</div>
                            )}

                            {codeTicket && (
                                <div className="mt-3">
                                    <div className={`alert ${codeTicket.status === 'VALID' ? 'alert-success' : 'alert-warning'} mb-0`}>
                                        <strong>
                                            {codeTicket.status === 'VALID' ? '✅ Billet valide'
                                            : codeTicket.status === 'USED' ? '🔵 Déjà utilisé'
                                            : '❌ Billet annulé'}
                                        </strong>
                                        <div className="mt-2 small">
                                            <div>Billet #{codeTicket.id}</div>
                                            <div>Réservation #{codeTicket.bookingId}</div>
                                            <div>Émis le {new Date(codeTicket.issuedAt).toLocaleString('fr-FR')}</div>
                                        </div>
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                </div>

            </div>
        </div>
    );
}

export default MyTickets;
