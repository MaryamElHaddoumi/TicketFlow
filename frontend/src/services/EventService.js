import axios from 'axios';

const API_URL = '/api/events';

class EventService {

    // Catalogue public paginé
    getPublishedEvents(page = 0, size = 20) {
        return axios.get(API_URL, { params: { page, size } });
    }

    // Recherche avancée
    searchEvents({ keyword, category, location, minPrice, maxPrice, from, to, page = 0, size = 20 } = {}) {
        return axios.get(`${API_URL}/search`, {
            params: { keyword, category, location, minPrice, maxPrice, from, to, page, size }
        });
    }

    // Fiche événement
    getEventById(id) {
        return axios.get(`${API_URL}/${id}`);
    }

    // Administration
    createEvent(event) {
        return axios.post(API_URL, event);
    }

    updateEvent(id, event) {
        return axios.put(`${API_URL}/${id}`, event);
    }

    publishEvent(id) {
        return axios.post(`${API_URL}/${id}/publish`);
    }

    closeEvent(id) {
        return axios.post(`${API_URL}/${id}/close`);
    }
}

export default new EventService();
