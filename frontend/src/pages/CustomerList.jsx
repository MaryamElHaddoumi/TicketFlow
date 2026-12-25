import { useEffect, useState } from 'react';
import CustomerService from '../services/CustomerService';
import AddCustomer from './AddCustomer';
import EditCustomer from './EditCustomer';

function CustomerList() {

    const [customers, setCustomers] = useState([]);
    const [search, setSearch] = useState('');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const [showAddModal, setShowAddModal] = useState(false);
    const [selectedCustomer, setSelectedCustomer] = useState(null);
    const [customerToDelete, setCustomerToDelete] = useState(null);
    const [deleting, setDeleting] = useState(false);

    useEffect(() => {
        loadCustomers();
    }, []);

    // Lister les clients
    const loadCustomers = async () => {
        try {
            setLoading(true);
            setError('');

            const response = await CustomerService.getAllCustomers();

            setCustomers(response.data);

        } catch (err) {
            setError("Impossible de charger les clients.");
            console.error(err);

        } finally {
            setLoading(false);
        }
    };

    // Supprimer un client
    const handleDelete = async () => {
        if (!customerToDelete) return;

        try {
            setDeleting(true);
            setError('');
            setSuccess('');

            await CustomerService.deleteCustomer(customerToDelete.id);

            setCustomerToDelete(null);
            setSuccess('Client supprimé avec succès !');

            await loadCustomers();

        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Impossible de supprimer le client."
            );
            setCustomerToDelete(null);

        } finally {
            setDeleting(false);
        }
    };

    // Recherche dynamique
    const filteredCustomers = customers.filter(customer =>
        `${customer.firstName} ${customer.lastName}
         ${customer.email} ${customer.phone || ''}`
            .toLowerCase()
            .includes(search.toLowerCase())
    );

    return (
        <div className="container py-5">

            {/* En-tête */}
            <div className="d-flex justify-content-between
                            align-items-center flex-wrap gap-3 mb-4">

                <div>
                    <h2 className="fw-bold">
                        Gestion des clients
                    </h2>

                    <p className="text-muted mb-0">
                        Gérez les clients de votre plateforme TicketFlow.
                    </p>
                </div>

                <button
                    className="btn btn-primary"
                    onClick={() => {
                        setSuccess('');
                        setShowAddModal(true);
                    }}
                >
                    <i className="bi bi-person-plus-fill me-2"></i>
                    Ajouter un client
                </button>

            </div>

            {/* Messages */}
            {success && (
                <div className="alert alert-success">
                    <i className="bi bi-check-circle-fill me-2"></i>
                    {success}
                </div>
            )}

            {error && (
                <div className="alert alert-danger">
                    {error}
                </div>
            )}

            {/* Statistiques */}
            <div className="card border-0 shadow-sm mb-4">

                <div className="card-body">

                    <h6 className="text-muted">
                        Total des clients
                    </h6>

                    <h2 className="text-primary fw-bold">
                        {customers.length}
                    </h2>

                </div>

            </div>

            {/* Liste des clients */}
            <div className="card border-0 shadow-sm">

                <div className="card-body">

                    <div className="d-flex justify-content-between
                                    align-items-center flex-wrap gap-3 mb-4">

                        <h5 className="fw-bold mb-0">
                            Liste des clients
                        </h5>

                        <input
                            type="text"
                            className="form-control"
                            style={{ maxWidth: '300px' }}
                            placeholder="Rechercher un client..."
                            value={search}
                            onChange={e => setSearch(e.target.value)}
                        />

                    </div>

                    {loading ? (
                        <p>Chargement des clients...</p>
                    ) : (

                        <div className="table-responsive">

                            <table className="table table-hover align-middle">

                                <thead className="table-dark">
                                <tr>
                                    <th>ID</th>
                                    <th>Prénom</th>
                                    <th>Nom</th>
                                    <th>Email</th>
                                    <th>Téléphone</th>
                                    <th className="text-center">
                                        Actions
                                    </th>
                                </tr>
                                </thead>

                                <tbody>

                                {filteredCustomers.length === 0 ? (

                                    <tr>
                                        <td
                                            colSpan="6"
                                            className="text-center text-muted py-4"
                                        >
                                            Aucun client trouvé.
                                        </td>
                                    </tr>

                                ) : (

                                    filteredCustomers.map(customer => (

                                        <tr key={customer.id}>

                                            <td>{customer.id}</td>
                                            <td>{customer.firstName}</td>
                                            <td>{customer.lastName}</td>
                                            <td>{customer.email}</td>
                                            <td>{customer.phone}</td>

                                            <td>
                                                <div className="d-flex
                                                        justify-content-center gap-2">

                                                    <button
                                                        className="btn btn-outline-primary btn-sm"
                                                        onClick={() => {
                                                            setSuccess('');
                                                            setSelectedCustomer(customer);
                                                        }}
                                                    >
                                                        <i className="bi bi-pencil-square me-1"></i>
                                                        Modifier
                                                    </button>

                                                    <button
                                                        className="btn btn-outline-danger btn-sm"
                                                        onClick={() => {
                                                            setSuccess('');
                                                            setCustomerToDelete(customer);
                                                        }}
                                                    >
                                                        <i className="bi bi-trash me-1"></i>
                                                        Supprimer
                                                    </button>

                                                </div>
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

            {/* Formulaire Ajouter */}
            {showAddModal && (
                <AddCustomer
                    onClose={() => setShowAddModal(false)}
                    onCustomerAdded={() => {
                        setSuccess('Client ajouté avec succès !');
                        loadCustomers();
                    }}
                />
            )}

            {/* Formulaire Modifier */}
            {selectedCustomer && (
                <EditCustomer
                    selectedCustomer={selectedCustomer}
                    onClose={() => setSelectedCustomer(null)}
                    onCustomerUpdated={() => {
                        setSuccess('Client modifié avec succès !');
                        loadCustomers();
                    }}
                />
            )}

            {/* Confirmation de suppression */}
            {customerToDelete && (

                <div className="modal-overlay">

                    <div className="customer-modal text-center">

                        <i className="bi bi-exclamation-circle
                                      text-danger display-4"></i>

                        <h4 className="fw-bold mt-3">
                            Confirmer la suppression
                        </h4>

                        <p className="text-muted mt-3">
                            Voulez-vous vraiment supprimer le client
                            {' '}
                            <strong>
                                {customerToDelete.firstName}
                                {' '}
                                {customerToDelete.lastName}
                            </strong> ?
                        </p>

                        <p className="text-danger">
                            Cette action est irréversible.
                        </p>

                        <div className="d-flex justify-content-center gap-3 mt-4">

                            <button
                                className="btn btn-light"
                                onClick={() => setCustomerToDelete(null)}
                                disabled={deleting}
                            >
                                Annuler
                            </button>

                            <button
                                className="btn btn-danger"
                                onClick={handleDelete}
                                disabled={deleting}
                            >
                                {deleting ? 'Suppression...' : 'Supprimer'}
                            </button>

                        </div>

                    </div>

                </div>

            )}

        </div>
    );
}

export default CustomerList;