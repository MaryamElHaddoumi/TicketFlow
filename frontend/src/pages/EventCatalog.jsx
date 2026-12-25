import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import EventService from '../services/EventService';

function StatusBadge({ status }) {
    const map = {
        PUBLISHED: { cls: 'bg-success', label: 'Disponible' },
        CLOSED:    { cls: 'bg-secondary', label: 'Fermé' },
        DRAFT:     { cls: 'bg-warning text-dark', label: 'Brouillon' },
        ARCHIVED:  { cls: 'bg-dark', label: 'Archivé' },
    };
    const s = map[status] ?? { cls: 'bg-light text-dark', label: status };
    return <span className={`badge ${s.cls}`}>{s.label}</span>;
}

function EventCatalog() {
    const navigate = useNavigate();

    const [events, setEvents]       = useState([]);
    const [loading, setLoading]     = useState(true);
    const [error, setError]         = useState('');
    const [page, setPage]           = useState(0);
    const [totalPages, setTotal]    = useState(0);

    // Filtres
    const [keyword,  setKeyword]    = useState('');
    const [category, setCategory]   = useState('');
    const [location, setLocation]   = useState('');
    const [minPrice, setMinPrice]   = useState('');
    const [maxPrice, setMaxPrice]   = useState('');

    useEffect(() => {
        load(0);
    // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    const load = async (p = 0) => {
        try {
            setLoading(true);
            setError('');
            let res;
            if (keyword || category || location || minPrice || maxPrice) {
                // Recherche par mot-clé (endpoint /search de ta copine)
                res = await EventService.searchEvents({ keyword: keyword || location || category });
                setEvents(Array.isArray(res.data) ? res.data : (res.data.content ?? []));
                setTotal(1);
            } else {
                // Catalogue public — retourne une List directement
                res = await EventService.getPublishedEvents();
                const data = Array.isArray(res.data) ? res.data : (res.data.content ?? []);
                setEvents(data);
                setTotal(res.data.totalPages ?? 1);
            }
            setPage(p);
        } catch {
            setError('Impossible de charger les événements.');
        } finally {
            setLoading(false);
        }
    };

    const handleSearch = (e) => { e.preventDefault(); load(0); };

    return (
        <div className="container py-5">

            {/* En-tête */}
            <div className="mb-4">
                <h2 className="fw-bold">
                    <i className="bi bi-calendar-event me-2 text-primary"></i>
                    Catalogue des événements
                </h2>
                <p className="text-muted mb-0">Découvrez les événements disponibles sur TicketFlow.</p>
            </div>

            {/* Filtres */}
            <div className="card border-0 shadow-sm mb-4">
                <div className="card-body">
                    <form onSubmit={handleSearch}>
                        <div className="row g-3">
                            <div className="col-12 col-md-4">
                                <input type="text" className="form-control" placeholder="Rechercher..."
                                    value={keyword} onChange={e => setKeyword(e.target.value)} />
                            </div>
                            <div className="col-6 col-md-2">
                                <input type="text" className="form-control" placeholder="Catégorie"
                                    value={category} onChange={e => setCategory(e.target.value)} />
                            </div>
                            <div className="col-6 col-md-2">
                                <input type="text" className="form-control" placeholder="Ville"
                                    value={location} onChange={e => setLocation(e.target.value)} />
                            </div>
                            <div className="col-6 col-md-2">
                                <input type="number" className="form-control" placeholder="Prix min"
                                    value={minPrice} onChange={e => setMinPrice(e.target.value)} min="0" />
                            </div>
                            <div className="col-6 col-md-1">
                                <input type="number" className="form-control" placeholder="Max"
                                    value={maxPrice} onChange={e => setMaxPrice(e.target.value)} min="0" />
                            </div>
                            <div className="col-12 col-md-1 d-flex gap-2">
                                <button type="submit" className="btn btn-primary w-100">
                                    <i className="bi bi-search"></i>
                                </button>
                                <button type="button" className="btn btn-light w-100"
                                    onClick={() => { setKeyword(''); setCategory(''); setLocation('');
                                                     setMinPrice(''); setMaxPrice(''); load(0); }}>
                                    <i className="bi bi-x-lg"></i>
                                </button>
                            </div>
                        </div>
                    </form>
                </div>
            </div>

            {/* Messages */}
            {error && <div className="alert alert-danger">{error}</div>}

            {/* Grille */}
            {loading ? (
                <div className="text-center py-5">
                    <div className="spinner-border text-primary"></div>
                    <p className="text-muted mt-3">Chargement...</p>
                </div>
            ) : events.length === 0 ? (
                <div className="text-center py-5 text-muted">
                    <i className="bi bi-calendar-x fs-1"></i>
                    <p className="mt-3">Aucun événement trouvé.</p>
                </div>
            ) : (
                <div className="row g-4">
                    {events.map(ev => (
                        <div key={ev.id} className="col-12 col-md-6 col-lg-4">
                            <div className="card border-0 shadow-sm h-100">
                                <div className="card-body d-flex flex-column">
                                    <div className="d-flex justify-content-between align-items-start mb-2">
                                        <span className="badge bg-light text-dark border">{ev.location}</span>
                                        <StatusBadge status={ev.status} />
                                    </div>
                                    <h5 className="fw-bold">{ev.name}</h5>
                                    <p className="text-muted small mb-1">
                                        <i className="bi bi-geo-alt me-1"></i>{ev.location}
                                    </p>
                                    <p className="text-muted small mb-3">
                                        <i className="bi bi-calendar3 me-1"></i>
                                        {ev.eventDate ? new Date(ev.eventDate).toLocaleString('fr-FR') : '—'}
                                    </p>
                                    <div className="d-flex justify-content-between align-items-center mt-auto">
                                        <div>
                                            <strong className="text-primary fs-5">{ev.price} €</strong>
                                            <div className="text-muted small">{ev.availableTickets} places</div>
                                        </div>
                                        <button
                                            className="btn btn-primary btn-sm"
                                            onClick={() => navigate(`/events/${ev.id}`)}
                                        >
                                            Voir <i className="bi bi-arrow-right ms-1"></i>
                                        </button>
                                    </div>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* Pagination */}
            {totalPages > 1 && (
                <div className="d-flex justify-content-center mt-5 gap-2">
                    <button className="btn btn-outline-secondary btn-sm"
                        disabled={page === 0} onClick={() => load(page - 1)}>
                        <i className="bi bi-chevron-left"></i>
                    </button>
                    <span className="align-self-center text-muted small">
                        Page {page + 1} / {totalPages}
                    </span>
                    <button className="btn btn-outline-secondary btn-sm"
                        disabled={page >= totalPages - 1} onClick={() => load(page + 1)}>
                        <i className="bi bi-chevron-right"></i>
                    </button>
                </div>
            )}
        </div>
    );
}

export default EventCatalog;
