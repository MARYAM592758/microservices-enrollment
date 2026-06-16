const API_BASE = 'http://localhost:8080';

const state = {
    cnie: '',
    courses: [],
    enrollments: [],
    capacities: new Map(),
    studentLoaded: false
};

const elements = {
    systemStatus: document.getElementById('systemStatus'),
    studentForm: document.getElementById('studentForm'),
    enrollForm: document.getElementById('enrollForm'),
    cnieInput: document.getElementById('cnieInput'),
    courseSelect: document.getElementById('courseSelect'),
    enrollmentTable: document.getElementById('enrollmentTable'),
    dashboardTitle: document.getElementById('dashboardTitle'),
    enrollmentCount: document.getElementById('enrollmentCount'),
    courseCount: document.getElementById('courseCount'),
    capacityList: document.getElementById('capacityList'),
    enrollButton: document.getElementById('enrollButton'),
    messageArea: document.getElementById('messageArea'),
    refreshButton: document.getElementById('refreshButton'),
    studentValidation: document.getElementById('studentValidation'),
    courseValidation: document.getElementById('courseValidation'),
    capacityValidation: document.getElementById('capacityValidation')
};

document.addEventListener('DOMContentLoaded', () => {
    bindEvents();
    loadCourses();
});

function bindEvents() {
    elements.studentForm.addEventListener('submit', (event) => {
        event.preventDefault();
        const cnie = elements.cnieInput.value.trim();
        if (!cnie) {
            showMessage('Enter a CNIE.', 'error');
            return;
        }
        state.cnie = cnie;
        loadEnrollments();
    });

    elements.enrollForm.addEventListener('submit', async (event) => {
        event.preventDefault();
        await enrollStudent();
    });

    elements.refreshButton.addEventListener('click', () => {
        if (state.cnie) {
            loadEnrollments();
        }
    });

    elements.courseSelect.addEventListener('change', updateValidationState);

    elements.cnieInput.addEventListener('input', () => {
        if (elements.cnieInput.value.trim() !== state.cnie) {
            state.studentLoaded = false;
            updateValidationState();
        }
    });
}

async function loadCourses() {
    setGatewayStatus('Gateway verification...', '');
    try {
        const courses = await requestJson('/api/courses');
        state.courses = Array.isArray(courses) ? courses : [];
        await loadCourseCapacities();
        renderCourses();
        renderCapacityList();
        updateValidationState();
        setGatewayStatus('Gateway connected', 'ok');
    } catch (error) {
        state.courses = [];
        state.capacities.clear();
        renderCourses();
        renderCapacityList();
        updateValidationState();
        setGatewayStatus('Gateway unavailable', 'error');
        showMessage(error.message, 'error');
    }
}

async function loadCourseCapacities() {
    state.capacities.clear();

    const results = await Promise.allSettled(
        state.courses.map((course) => requestJson(`/api/enrollments/courses/${course.id}/capacity`))
    );

    results.forEach((result) => {
        if (result.status === 'fulfilled' && result.value) {
            state.capacities.set(String(result.value.courseId), result.value);
        }
    });
}

async function loadEnrollments() {
    if (!state.cnie) {
        return;
    }

    elements.dashboardTitle.textContent = `CNIE ${state.cnie}`;
    setLoadingRow('Loading enrollments...');

    try {
        const enrollments = await requestJson(`/api/enrollments/student/${encodeURIComponent(state.cnie)}`);
        state.enrollments = Array.isArray(enrollments) ? enrollments : [];
        state.studentLoaded = true;
        renderEnrollments();
        updateValidationState();
        showMessage('Dashboard updated.', 'ok');
    } catch (error) {
        state.enrollments = [];
        state.studentLoaded = false;
        renderEnrollments();
        updateValidationState();
        showMessage(error.message, 'error');
    }
}

async function enrollStudent() {
    const courseId = elements.courseSelect.value;
    if (!state.cnie) {
        showMessage('Load a student CNIE before enrolling.', 'error');
        return;
    }
    if (!courseId) {
        showMessage('Select a course.', 'error');
        return;
    }

    try {
        await requestJson('/api/enrollments', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                cnie: state.cnie,
                courseId: Number(courseId)
            })
        });
        showMessage('Enrollment created.', 'ok');
        await loadCourses();
        await loadEnrollments();
    } catch (error) {
        showMessage(error.message, 'error');
        updateValidationState();
    }
}

async function deleteEnrollment(enrollmentId) {
    try {
        await requestText(`/api/enrollments/${enrollmentId}`, { method: 'DELETE' });
        showMessage('Enrollment cancelled.', 'ok');
        await loadCourses();
        await loadEnrollments();
    } catch (error) {
        showMessage(error.message, 'error');
    }
}

function renderCourses() {
    elements.courseCount.textContent = state.courses.length.toString();
    elements.courseSelect.innerHTML = '';

    if (state.courses.length === 0) {
        const option = document.createElement('option');
        option.value = '';
        option.textContent = 'No courses available';
        elements.courseSelect.appendChild(option);
        return;
    }

    const placeholder = document.createElement('option');
    placeholder.value = '';
    placeholder.textContent = 'Select a course';
    elements.courseSelect.appendChild(placeholder);

    state.courses.forEach((course) => {
        const capacity = state.capacities.get(String(course.id));
        const option = document.createElement('option');
        option.value = course.id;
        option.disabled = Boolean(capacity && capacity.full);
        option.textContent = buildCourseOptionLabel(course, capacity);
        elements.courseSelect.appendChild(option);
    });
}

function renderCapacityList() {
    elements.capacityList.innerHTML = '';

    if (state.courses.length === 0) {
        return;
    }

    state.courses.forEach((course) => {
        const capacity = state.capacities.get(String(course.id));
        const enrolled = capacity ? capacity.enrolledCount : 0;
        const max = capacity ? capacity.maxStudents : 3;
        const remaining = capacity ? capacity.remainingSeats : max;
        const percentage = Math.min(100, Math.round((enrolled / max) * 100));

        const item = document.createElement('div');
        item.className = `capacity-item ${capacity && capacity.full ? 'full' : ''}`;
        item.innerHTML = `
            <div class="capacity-topline">
                <strong>${escapeHtml(course.title)}</strong>
                <strong>${remaining}/${max} seats</strong>
            </div>
            <span>${enrolled} enrolled, ${remaining} remaining</span>
            <div class="capacity-bar">
                <div class="capacity-fill" style="width: ${percentage}%"></div>
            </div>
        `;
        elements.capacityList.appendChild(item);
    });
}

function renderEnrollments() {
    elements.enrollmentCount.textContent = state.enrollments.length.toString();
    elements.enrollmentTable.innerHTML = '';

    if (state.enrollments.length === 0) {
        const row = document.createElement('tr');
        row.innerHTML = '<td colspan="5" class="empty-cell">No enrollment found for this CNIE.</td>';
        elements.enrollmentTable.appendChild(row);
        return;
    }

    state.enrollments.forEach((enrollment) => {
        const row = document.createElement('tr');

        const statusClass = enrollment.deletable ? 'open' : 'locked';
        const statusText = enrollment.deletable ? 'Cancellable' : 'Locked';
        const action = enrollment.deletable
            ? `<button type="button" class="danger-action" data-delete="${enrollment.enrollmentId}">Delete</button>`
            : '<button type="button" disabled>Locked</button>';

        row.innerHTML = `
            <td class="course-title">${escapeHtml(enrollment.courseName)}</td>
            <td>${escapeHtml(enrollment.studentCnie)}</td>
            <td>${formatDate(enrollment.date)}</td>
            <td><span class="badge ${statusClass}">${statusText}</span></td>
            <td>${action}</td>
        `;

        elements.enrollmentTable.appendChild(row);
    });

    elements.enrollmentTable.querySelectorAll('[data-delete]').forEach((button) => {
        button.addEventListener('click', () => deleteEnrollment(button.dataset.delete));
    });
}

function setLoadingRow(text) {
    elements.enrollmentTable.innerHTML = `<tr><td colspan="5" class="empty-cell">${escapeHtml(text)}</td></tr>`;
}

async function requestJson(path, options = {}) {
    const response = await fetch(`${API_BASE}${path}`, options);
    const text = await response.text();

    if (!response.ok) {
        throw new Error(text || `Request failed with status ${response.status}`);
    }

    return text ? JSON.parse(text) : null;
}

async function requestText(path, options = {}) {
    const response = await fetch(`${API_BASE}${path}`, options);
    const text = await response.text();

    if (!response.ok) {
        throw new Error(text || `Request failed with status ${response.status}`);
    }

    return text;
}

function showMessage(message, type) {
    elements.messageArea.textContent = message;
    elements.messageArea.className = `message ${type || ''}`;
}

function setGatewayStatus(message, type) {
    elements.systemStatus.textContent = message;
    elements.systemStatus.className = `status-pill ${type || ''}`;
}

function updateValidationState() {
    setValidation(elements.studentValidation, state.studentLoaded, state.cnie ? 'Student found through Student Service' : 'Enter a CNIE first');

    const selectedCourseId = elements.courseSelect.value;
    const hasCourse = Boolean(selectedCourseId);
    setValidation(elements.courseValidation, hasCourse, hasCourse ? 'Course selected from Course Service catalog' : 'Select a course from the loaded list');

    const capacity = state.capacities.get(String(selectedCourseId));
    const hasCapacity = hasCourse && capacity && !capacity.full;
    const capacityMessage = !hasCourse
        ? 'Select a course to check capacity'
        : capacity && capacity.full
            ? 'Course is full: maximum 3 students reached'
            : 'Course has available seats';
    setValidation(elements.capacityValidation, hasCapacity, capacityMessage, hasCourse && capacity && capacity.full);
    elements.enrollButton.disabled = !(state.studentLoaded && hasCourse && hasCapacity);
}

function setValidation(element, ok, message, error = false) {
    element.className = `validation-row ${ok ? 'ok' : error ? 'error' : ''}`;
    element.querySelector('small').textContent = message;
}

function buildCourseOptionLabel(course, capacity) {
    if (!capacity) {
        return `${course.title} (${course.credits} credits)`;
    }

    const availability = capacity.full
        ? 'full'
        : `${capacity.remainingSeats}/${capacity.maxStudents} seats`;
    return `${course.title} (${course.credits} credits, ${availability})`;
}

function formatDate(value) {
    if (!value) {
        return '';
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return value;
    }

    return date.toLocaleString('fr-FR', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#039;');
}
