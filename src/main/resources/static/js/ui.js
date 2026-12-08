'use strict';

function showNotice(element, kind, text) {
    element.className = 'notice ' + kind;
    // textContent, never innerHTML: customer names and notes come from a form,
    // so treating them as markup would be an injection hole.
    element.textContent = text;
    element.hidden = false;
}

function hideNotice(element) {
    element.hidden = true;
    element.textContent = '';
}

function clearChildren(element) {
    while (element.firstChild) {
        element.removeChild(element.firstChild);
    }
}

/** "2027-03-01T13:30:00" -> "2027-03-01, 13:30" */
function formatWhen(localDateTime) {
    const parts = localDateTime.split('T');
    return parts[0] + ', ' + parts[1].slice(0, 5);
}

/** "13:30:00" -> "13:30" */
function formatTime(localTime) {
    return localTime.slice(0, 5);
}

/**
 * Today as YYYY-MM-DD in LOCAL time.
 *
 * Deliberately not toISOString(): that converts to UTC first, so east of
 * Greenwich late in the evening it reports tomorrow, and west of it early in
 * the morning it reports yesterday.
 */
function todayIso() {
    const now = new Date();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return now.getFullYear() + '-' + month + '-' + day;
}

function createElement(tag, className, text) {
    const element = document.createElement(tag);
    if (className) {
        element.className = className;
    }
    if (text !== undefined && text !== null) {
        element.textContent = text;
    }
    return element;
}
