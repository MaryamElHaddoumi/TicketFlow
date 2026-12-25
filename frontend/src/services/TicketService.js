import axios from 'axios';

const API_URL = '/api/tickets';

class TicketService {

    getTicketById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    getTicketByCode(code) {
        return axios.get(`${API_URL}/code/${code}`);
    }

    getMyTickets(customerId) {
        return axios.get(`${API_URL}/customer/${customerId}`);
    }

    getTicketsByBooking(bookingId) {
        return axios.get(`${API_URL}/booking/${bookingId}`);
    }

    useTicket(id) {
        return axios.post(`${API_URL}/${id}/use`);
    }

    cancelTicket(id) {
        return axios.post(`${API_URL}/${id}/cancel`);
    }
}

export default new TicketService();
