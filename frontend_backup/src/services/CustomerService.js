import axios from 'axios';

const API_URL = '/api/customers';

class CustomerService {

    // Lister tous les clients
    getAllCustomers() {
        return axios.get(API_URL);
    }

    // Récupérer un client par son ID
    getCustomerById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    // Ajouter un client
    addCustomer(customer) {
        return axios.post(API_URL, customer);
    }

    // Modifier un client
    updateCustomer(id, customer) {
        return axios.put(`${API_URL}/${id}`, customer);
    }

    // Supprimer un client
    deleteCustomer(id) {
        return axios.delete(`${API_URL}/${id}`);
    }
}

export default new CustomerService();