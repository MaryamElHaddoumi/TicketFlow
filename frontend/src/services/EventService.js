import axios from 'axios';

const API_URL = '/api/events';

class EventService {

    getPublishedEvents() {
        return axios.get(API_URL);
    }

    searchEvents({ keyword, page = 0, size = 20 } = {}) {
        return axios.get(`${API_URL}/search`, {
            params: { keyword }
        });
    }

    getEventById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    createEvent(event) {
        return axios.post(API_URL, event);
    }

    updateEvent(id, event) {
        return axios.put(`${API_URL}/${id}`, event);
    }

    publishEvent(id) {
        return axios.patch(`${API_URL}/${id}/publish`);
    }

    closeEvent(id) {
        return axios.patch(`${API_URL}/${id}/close`);
    }

    checkAvailability(id, quantity) {
        return axios.get(`${API_URL}/${id}/availability`, { params: { quantity } });
    }

    // Admin
    getAllEventsAdmin() {
        return axios.get(`${API_URL}/admin`);
    }
}

export default new EventService();
