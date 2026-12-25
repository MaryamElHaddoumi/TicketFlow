import axios from 'axios';

const API_URL = '/api/bookings';

class BookingService {

    createBooking(request) {
        return axios.post(API_URL, request);
    }

    getBookingById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    getMyBookings(customerId) {
        return axios.get(`${API_URL}/customer/${customerId}`);
    }

    getAllBookings() {
        return axios.get(API_URL);
    }

    confirmBooking(id) {
        return axios.post(`${API_URL}/${id}/confirm`);
    }

    cancelBooking(id) {
        return axios.post(`${API_URL}/${id}/cancel`);
    }
}

export default new BookingService();
