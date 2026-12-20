import axios from 'axios';

const API_URL = '/api/v1/payments';

class PaymentService {

    // Initier un paiement
    initiatePayment(paymentRequest) {
        return axios.post(API_URL, paymentRequest);
    }

    // Simuler le résultat d'un paiement PENDING (profils dev/démo uniquement)
    simulatePayment(id, result, reason) {
        return axios.post(`${API_URL}/${id}/simulate`, { result, reason });
    }

    // Annuler un paiement PENDING
    cancelPayment(id, reason) {
        return axios.post(`${API_URL}/${id}/cancel`, reason ? { reason } : {});
    }

    // Récupérer un paiement par ID
    getPaymentById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    // Historique des paiements d'une réservation
    getPaymentsByBookingId(bookingId) {
        return axios.get(`${API_URL}/booking/${bookingId}`);
    }

    // Historique des paiements de l'utilisateur authentifié
    getMyPayments() {
        return axios.get(`${API_URL}/me`);
    }

    // Tous les paiements (admin)
    getAllPayments() {
        return axios.get(API_URL);
    }

    // Historique des tentatives et callbacks (admin)
    getPaymentAttempts(id) {
        return axios.get(`${API_URL}/${id}/attempts`);
    }

    // Rembourser un paiement (admin)
    refundPayment(id, reason) {
        return axios.post(`${API_URL}/${id}/refund`, reason ? { reason } : {});
    }
}

export default new PaymentService();
