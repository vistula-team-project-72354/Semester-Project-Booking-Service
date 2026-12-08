'use strict';

const statusFilter = document.getElementById('status');
const reloadButton = document.getElementById('reload');
const listBox = document.getElementById('bookings');
const listHint = document.getElementById('list-hint');
const pageError = document.getElementById('page-error');
const pageOk = document.getElementById('page-ok');

/**
 * Mirrors the transition table in BookingStatus on the server.
 *
 * It exists only to avoid drawing buttons that cannot work. The server remains
 * the authority: if this copy ever drifts, the request comes back as 409 and
 * that is handled below rather than hidden.
 */
const ALLOWED_TRANSITIONS = {
    NEW: ['CONFIRMED', 'DECLINED'],
    CONFIRMED: ['DONE', 'DECLINED'],
    DECLINED: [],
    DONE: []
};

const ACTION_LABELS = {
    CONFIRMED: 'Confirm',
    DECLINED: 'Decline',
    DONE: 'Mark done'
};

function renderBooking(booking) {
    const card = createElement('div', 'booking');

    const endTime = booking.endsAt.split('T')[1].slice(0, 5);
    const head = createElement('div', 'booking-head');
    head.appendChild(createElement('span', 'booking-when', formatWhen(booking.startsAt) + '-' + endTime));
    head.appendChild(createElement('span', 'status status-' + booking.status, booking.status));
    card.appendChild(head);

    const details = document.createElement('dl');
    const addRow = function (term, value) {
        details.appendChild(createElement('dt', null, term));
        details.appendChild(createElement('dd', null, value));
    };
    addRow('Service', booking.service.name);
    addRow('Name', booking.customerName);
    addRow('Phone', booking.customerPhone);
    if (booking.customerEmail) {
        addRow('E-mail', booking.customerEmail);
    }
    if (booking.note) {
        addRow('Note', booking.note);
    }
    addRow('Id', String(booking.id));
    card.appendChild(details);

    const actions = createElement('div', 'actions');
    const targets = ALLOWED_TRANSITIONS[booking.status] || [];
    targets.forEach(function (target) {
        const button = createElement('button', target === 'DECLINED' ? null : 'primary', ACTION_LABELS[target]);
        button.type = 'button';
        button.addEventListener('click', function () {
            changeStatus(booking.id, target);
        });
        actions.appendChild(button);
    });
    const deleteButton = createElement('button', null, 'Delete');
    deleteButton.type = 'button';
    deleteButton.addEventListener('click', function () {
        removeBooking(booking);
    });
    actions.appendChild(deleteButton);
    card.appendChild(actions);

    return card;
}

async function load() {
    hideNotice(pageError);
    listHint.textContent = 'Loading...';
    try {
        const bookings = await api.bookings(statusFilter.value);
        clearChildren(listBox);
        if (bookings.length === 0) {
            listHint.textContent = 'No bookings match this filter.';
            return;
        }
        listHint.textContent = bookings.length + ' booking(s), earliest first.';
        bookings.forEach(function (booking) {
            listBox.appendChild(renderBooking(booking));
        });
    } catch (error) {
        clearChildren(listBox);
        listHint.textContent = '';
        showNotice(pageError, 'bad', 'Could not load bookings: ' + error.message);
    }
}

async function changeStatus(id, status) {
    hideNotice(pageError);
    hideNotice(pageOk);
    try {
        const updated = await api.changeStatus(id, status);
        showNotice(pageOk, 'ok', 'Booking ' + updated.id + ' is now ' + updated.status + '.');
    } catch (error) {
        // 409 here means the booking moved on since the page was drawn, so the
        // list is reloaded below and the server's reason is shown as is.
        showNotice(pageError, error.status === 409 ? 'warn' : 'bad', error.message);
    }
    await load();
}

async function removeBooking(booking) {
    const question = 'Delete the booking for ' + booking.customerName
        + ' on ' + formatWhen(booking.startsAt) + '? This cannot be undone.';
    if (!window.confirm(question)) {
        return;
    }
    hideNotice(pageError);
    hideNotice(pageOk);
    try {
        await api.deleteBooking(booking.id);
        showNotice(pageOk, 'ok', 'Booking ' + booking.id + ' deleted.');
    } catch (error) {
        showNotice(pageError, 'bad', error.message);
    }
    await load();
}

// The filter and the reload button start a fresh view, so the message left by
// the previous action no longer describes what is on screen. changeStatus and
// removeBooking call load() directly, which keeps their own message visible.
function reload() {
    hideNotice(pageOk);
    return load();
}

statusFilter.addEventListener('change', reload);
reloadButton.addEventListener('click', reload);

load();
