'use strict';

/**
 * Raised for every non-2xx response, carrying the ApiError body the backend
 * sends so a caller can read the per-field detail of a 400.
 */
class ApiError extends Error {

    constructor(status, body) {
        super((body && body.message) || ('HTTP ' + status));
        this.status = status;
        this.body = body || null;
    }

    /** Validation problems as { fieldName: message }; empty for other errors. */
    fieldErrors() {
        const problems = this.body && this.body.fields;
        const result = {};
        if (!problems) {
            return result;
        }
        problems.forEach(function (problem) {
            result[problem.field] = problem.message;
        });
        return result;
    }
}

/**
 * One place that knows how this API answers: 204 carries no body, errors carry
 * an ApiError document, everything else is JSON.
 */
async function apiRequest(path, options) {
    const settings = Object.assign({ headers: { 'Content-Type': 'application/json' } }, options || {});
    const response = await fetch(path, settings);

    if (response.status === 204) {
        return null;
    }

    const text = await response.text();
    let body = null;
    if (text) {
        try {
            body = JSON.parse(text);
        } catch (ignored) {
            // A response that is not JSON - for example the container's own
            // 405 page - still has a usable status code.
            body = null;
        }
    }

    if (!response.ok) {
        throw new ApiError(response.status, body);
    }
    return body;
}

const api = {

    activeServices() {
        return apiRequest('/api/services?active=true');
    },

    availability(serviceId, date) {
        return apiRequest('/api/services/' + serviceId + '/availability?date=' + date);
    },

    createBooking(payload) {
        return apiRequest('/api/bookings', { method: 'POST', body: JSON.stringify(payload) });
    },

    bookings(status) {
        return apiRequest('/api/bookings' + (status ? '?status=' + status : ''));
    },

    changeStatus(id, status) {
        return apiRequest('/api/bookings/' + id + '/status', {
            method: 'PUT',
            body: JSON.stringify({ status: status })
        });
    },

    deleteBooking(id) {
        return apiRequest('/api/bookings/' + id, { method: 'DELETE' });
    }
};
