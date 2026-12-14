import axios from 'axios';

const API_URL = '/api/payments';

class PaymentService {

    // Initier un paiement
    initiatePayment(paymentRequest) {
        return axios.post(API_URL, paymentRequest);
    }

    // Récupérer un paiement par ID
    getPaymentById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    // Historique des paiements d'une réservation
    getPaymentsByBookingId(bookingId) {
        return axios.get(`${API_URL}/booking/${bookingId}`);
    }

    // Historique des paiements d'un utilisateur
    getMyPayments() {
        return axios.get(`${API_URL}/my`);
    }

    // Tous les paiements (admin)
    getAllPayments() {
        return axios.get(API_URL);
    }

    // Rembourser un paiement (admin)
    refundPayment(id) {
        return axios.post(`${API_URL}/${id}/refund`);
    }
}

export default new PaymentService();
