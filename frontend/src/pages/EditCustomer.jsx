import { useState } from 'react';
import CustomerService from '../services/CustomerService';

function EditCustomer({ selectedCustomer, onClose, onCustomerUpdated }) {

    const [customer, setCustomer] = useState({
        firstName: selectedCustomer.firstName,
        lastName: selectedCustomer.lastName,
        email: selectedCustomer.email,
        phone: selectedCustomer.phone || ''
    });

    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        setCustomer({
            ...customer,
            [e.target.name]: e.target.value
        });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        try {
            setLoading(true);
            setError('');

            await CustomerService.updateCustomer(
                selectedCustomer.id,
                customer
            );

            onCustomerUpdated();
            onClose();

        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Impossible de modifier le client."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="modal-overlay">
            <div className="customer-modal">

                <div className="d-flex justify-content-between
                                align-items-center mb-4">

                    <h4 className="fw-bold mb-0">
                        Modifier un client
                    </h4>

                    <button
                        type="button"
                        className="btn-close"
                        onClick={onClose}
                        disabled={loading}
                    />
                </div>

                {error && (
                    <div className="alert alert-danger">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit}>

                    <div className="mb-3">
                        <label className="form-label">Prénom</label>
                        <input
                            type="text"
                            name="firstName"
                            className="form-control"
                            value={customer.firstName}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div className="mb-3">
                        <label className="form-label">Nom</label>
                        <input
                            type="text"
                            name="lastName"
                            className="form-control"
                            value={customer.lastName}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div className="mb-3">
                        <label className="form-label">Email</label>
                        <input
                            type="email"
                            name="email"
                            className="form-control"
                            value={customer.email}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div className="mb-4">
                        <label className="form-label">Téléphone</label>
                        <input
                            type="tel"
                            name="phone"
                            className="form-control"
                            value={customer.phone}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div className="d-flex justify-content-end gap-2">

                        <button
                            type="button"
                            className="btn btn-light"
                            onClick={onClose}
                            disabled={loading}
                        >
                            Annuler
                        </button>

                        <button
                            type="submit"
                            className="btn btn-primary"
                            disabled={loading}
                        >
                            {loading ? 'Modification...' : 'Enregistrer'}
                        </button>

                    </div>

                </form>
            </div>
        </div>
    );
}

export default EditCustomer;