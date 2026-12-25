import axios from 'axios';

const API_URL = '/api/payments';

class PaymentService {

    initiatePayment(paymentRequest) {
        return axios.post(API_URL, paymentRequest);
    }

    getPaymentById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    getPaymentsByBookingId(bookingId) {
        return axios.get(`${API_URL}/booking/${bookingId}`);
    }

    getAllPayments() {
        return axios.get(API_URL);
    }

    refundPayment(id) {
        return axios.post(`${API_URL}/${id}/refund`);
    }
}

export default new PaymentService();
