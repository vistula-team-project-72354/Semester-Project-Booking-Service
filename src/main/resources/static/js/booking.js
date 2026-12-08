'use strict';

const serviceSelect = document.getElementById('service');
const dateInput = document.getElementById('date');
const slotsBox = document.getElementById('slots');
const slotsHint = document.getElementById('slots-hint');
const serviceHint = document.getElementById('service-hint');
const pageError = document.getElementById('page-error');
const form = document.getElementById('booking-form');
const submitButton = document.getElementById('submit');
const detailsSection = document.getElementById('details');
const resultSection = document.getElementById('result');
const resultText = document.getElementById('result-text');
const againButton = document.getElementById('again');

let services = [];
let chosenSlot = null;

function selectedService() {
    return services.find(function (service) {
        return String(service.id) === serviceSelect.value;
    }) || null;
}

function clearFieldErrors() {
    document.querySelectorAll('[data-error-for]').forEach(function (element) {
        element.hidden = true;
        element.textContent = '';
    });
}

function showFieldErrors(errors) {
    Object.keys(errors).forEach(function (field) {
        const element = document.querySelector('[data-error-for="' + field + '"]');
        if (element) {
            element.textContent = errors[field];
            element.hidden = false;
        }
    });
}

function describeService() {
    const service = selectedService();
    if (!service) {
        serviceHint.textContent = '';
        return;
    }
    serviceHint.textContent = service.durationMinutes + ' minutes, ' + service.price + ' PLN';
}

async function loadServices() {
    try {
        services = await api.activeServices();
        clearChildren(serviceSelect);
        if (services.length === 0) {
            serviceSelect.appendChild(createElement('option', null, 'No services available'));
            return;
        }
        services.forEach(function (service) {
            const option = createElement('option', null, service.name);
            option.value = String(service.id);
            serviceSelect.appendChild(option);
        });
        describeService();
        await loadSlots();
    } catch (error) {
        showNotice(pageError, 'bad', 'Could not load the services: ' + error.message);
    }
}

function renderSlots(availability) {
    clearChildren(slotsBox);
    chosenSlot = null;
    updateSubmitState();

    if (availability.freeSlots.length === 0) {
        slotsHint.textContent = 'Nothing free on this day between '
            + formatTime(availability.opensAt) + ' and ' + formatTime(availability.closesAt)
            + '. Try another date.';
        return;
    }

    slotsHint.textContent = availability.freeSlots.length + ' free start times, '
        + availability.durationMinutes + ' minutes each.';

    availability.freeSlots.forEach(function (slot) {
        const button = createElement('button', null, formatTime(slot));
        button.type = 'button';
        button.setAttribute('aria-pressed', 'false');
        button.addEventListener('click', function () {
            slotsBox.querySelectorAll('button').forEach(function (other) {
                other.setAttribute('aria-pressed', 'false');
            });
            button.setAttribute('aria-pressed', 'true');
            chosenSlot = slot;
            updateSubmitState();
        });
        slotsBox.appendChild(button);
    });
}

async function loadSlots() {
    hideNotice(pageError);
    const service = selectedService();
    if (!service || !dateInput.value) {
        clearChildren(slotsBox);
        slotsHint.textContent = 'Choose a service and a date to see free times.';
        chosenSlot = null;
        updateSubmitState();
        return;
    }
    slotsHint.textContent = 'Loading free times...';
    try {
        renderSlots(await api.availability(service.id, dateInput.value));
    } catch (error) {
        clearChildren(slotsBox);
        slotsHint.textContent = '';
        showNotice(pageError, 'bad', 'Could not load free times: ' + error.message);
    }
}

function updateSubmitState() {
    submitButton.disabled = chosenSlot === null;
}

function buildPayload() {
    const payload = {
        serviceId: Number(serviceSelect.value),
        customerName: document.getElementById('customerName').value.trim(),
        customerPhone: document.getElementById('customerPhone').value.trim(),
        startsAt: dateInput.value + 'T' + chosenSlot
    };
    const email = document.getElementById('customerEmail').value.trim();
    if (email) {
        payload.customerEmail = email;
    }
    const note = document.getElementById('note').value.trim();
    if (note) {
        payload.note = note;
    }
    return payload;
}

async function submitBooking(event) {
    event.preventDefault();
    clearFieldErrors();
    hideNotice(pageError);
    submitButton.disabled = true;

    try {
        const booking = await api.createBooking(buildPayload());
        showNotice(resultText, 'ok', booking.service.name + ' on ' + formatWhen(booking.startsAt)
            + ' for ' + booking.customerName + '. Status: ' + booking.status + '.');
        detailsSection.hidden = true;
        resultSection.hidden = false;
        // The slot just taken is no longer free: refresh the list behind the result.
        await loadSlots();
    } catch (error) {
        if (error.status === 400) {
            showFieldErrors(error.fieldErrors());
            showNotice(pageError, 'bad', 'Please check the highlighted fields.');
        } else if (error.status === 409) {
            // Someone took the slot first, or the time falls outside opening
            // hours. Either way the slot list on screen is stale.
            showNotice(pageError, 'warn', error.message);
            await loadSlots();
        } else {
            showNotice(pageError, 'bad', error.message);
        }
    } finally {
        updateSubmitState();
    }
}

function startOver() {
    form.reset();
    resultSection.hidden = true;
    detailsSection.hidden = false;
    hideNotice(resultText);
    loadSlots();
}

serviceSelect.addEventListener('change', function () {
    describeService();
    loadSlots();
});
dateInput.addEventListener('change', loadSlots);
form.addEventListener('submit', submitBooking);
againButton.addEventListener('click', startOver);

dateInput.value = todayIso();
dateInput.min = todayIso();
loadServices();
