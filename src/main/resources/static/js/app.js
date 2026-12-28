let authHeader = null;
let currentUser = null;
let currentStudentTest = null;
let lastTeacherTests = [];
const expandedAttempts = new Set();

function showAlert(message, isError = false) {
    const box = document.getElementById('alertBox');
    box.textContent = message;
    box.className = `alert ${isError ? 'alert-error' : 'alert-success'}`;
    box.classList.remove('hidden');
}

function hideAlert() {
    document.getElementById('alertBox').classList.add('hidden');
}

async function apiFetch(url, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
        ...(authHeader ? { 'Authorization': authHeader } : {}),
        ...(options.headers || {})
    };
    const response = await fetch(url, { ...options, headers });
    let data = null;
    try {
        data = await response.json();
    } catch (_) {}

    if (!response.ok) {
        const msg = (data && data.message) ? data.message : response.statusText;
        throw new Error(`HTTP ${response.status}: ${msg}`);
    }
    return data;
}

function switchAuthTab(tab) {
    hideAlert();
    const isLogin = tab === 'login';
    document.getElementById('tabLoginBtn').classList.toggle('active', isLogin);
    document.getElementById('tabRegisterBtn').classList.toggle('active', !isLogin);
    document.getElementById('loginFormBlock').classList.toggle('hidden', !isLogin);
    document.getElementById('registerFormBlock').classList.toggle('hidden', isLogin);
}

async function login() {
    hideAlert();
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value.trim();
    if (!username || !password) {
        return showAlert('HTTP 400 Bad Request: Введите логин и пароль', true);
    }

    authHeader = 'Basic ' + btoa(username + ':' + password);
    try {
        currentUser = await apiFetch('/api/auth/me');
        renderWorkspace();
    } catch (err) {
        authHeader = null;
        showAlert('HTTP 401 Unauthorized: Неверный логин или пароль', true);
    }
}

async function register() {
    hideAlert();
    const fullName = document.getElementById('regFullName').value.trim();
    const username = document.getElementById('regUsername').value.trim();
    const password = document.getElementById('regPassword').value.trim();
    const role = document.getElementById('regRole').value;

    try {
        const created = await apiFetch('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify({ fullName, username, password, role })
        });
        authHeader = 'Basic ' + btoa(username + ':' + password);
        currentUser = created;
        renderWorkspace();
        showAlert(`HTTP 201 Created: Аккаунт "${created.fullName}" успешно создан`);
    } catch (err) {
        showAlert(err.message, true);
    }
}

function logout() {
    authHeader = null;
    currentUser = null;
    expandedAttempts.clear();
    hideAlert();
    document.getElementById('userBar').classList.add('hidden');
    document.getElementById('teacherView').classList.add('hidden');
    document.getElementById('studentView').classList.add('hidden');
    document.getElementById('loginView').classList.remove('hidden');
}

function renderWorkspace() {
    document.getElementById('loginView').classList.add('hidden');
    document.getElementById('userBar').classList.remove('hidden');
    document.getElementById('currentUserLabel').textContent = `${currentUser.fullName} (${currentUser.role})`;

    if (currentUser.role === 'TEACHER') {
        document.getElementById('teacherView').classList.remove('hidden');
        document.getElementById('questionsBuilder').innerHTML = '';
        addQuestionBlock();
        loadTeacherTests();
    } else {
        document.getElementById('studentView').classList.remove('hidden');
        document.getElementById('studentQuizContainer').classList.add('hidden');
        document.getElementById('studentResultCard').classList.add('hidden');
    }
}

// --- КАБИНЕТ ПРЕПОДАВАТЕЛЯ ---
function addQuestionBlock() {
    const container = document.getElementById('questionsBuilder');
    const idx = container.children.length + 1;
    const radioGroupName = 'correct_q_' + Date.now() + '_' + idx;

    const div = document.createElement('div');
    div.className = 'q-box';
    div.dataset.radioGroup = radioGroupName;

    div.innerHTML =
        '<label>Вопрос #' + idx + '</label>' +
        '<input type="text" class="q-text" placeholder="Текст вопроса">' +
        '<div class="options-list"></div>' +
        '<button type="button" class="btn btn-outline btn-sm" style="margin-top: 10px;" onclick="addOptionRow(this)">+ Добавить вариант</button>';

    container.appendChild(div);

    const addBtn = div.querySelector('button');
    addOptionRow(addBtn, true);
    addOptionRow(addBtn, false);
}

function addOptionRow(btn, isDefaultChecked = false) {
    const qBox = btn.closest('.q-box');
    const optionsList = qBox.querySelector('.options-list');
    const optNum = optionsList.children.length + 1;
    const radioGroupName = qBox.dataset.radioGroup;

    const row = document.createElement('div');
    row.className = 'option-row';
    row.innerHTML =
        '<input type="radio" name="' + radioGroupName + '"' + (isDefaultChecked ? ' checked' : '') + '>' +
        '<input type="text" class="opt-text" placeholder="Вариант ' + optNum + '">';

    optionsList.appendChild(row);
}

async function createTest() {
    hideAlert();
    const title = document.getElementById('testTitle').value.trim();
    const qBoxes = document.querySelectorAll('.q-box');

    const questions = Array.from(qBoxes).map(box => {
        const text = box.querySelector('.q-text').value.trim();
        const optionRows = Array.from(box.querySelectorAll('.option-row'));
        const options = optionRows.map(row => ({
            text: row.querySelector('.opt-text').value.trim(),
            correct: row.querySelector('input[type="radio"]').checked
        }));
        return { text, options };
    });

    try {
        const created = await apiFetch('/api/teacher/tests', {
            method: 'POST',
            body: JSON.stringify({ title, questions })
        });
        showAlert('HTTP 201 Created: Тест создан! Код-ссылка для группы: ' + created.shareCode);
        document.getElementById('testTitle').value = '';
        document.getElementById('questionsBuilder').innerHTML = '';
        addQuestionBlock();
        loadTeacherTests();
    } catch (err) {
        showAlert(err.message, true);
    }
}


async function loadTeacherTests() {
    try {
        lastTeacherTests = await apiFetch('/api/teacher/tests');
        renderTeacherTests();
    } catch (err) {
        showAlert(err.message, true);
    }
}

function toggleAttemptDetails(attemptKey) {
    if (expandedAttempts.has(attemptKey)) {
        expandedAttempts.delete(attemptKey);
    } else {
        expandedAttempts.add(attemptKey);
    }
    renderTeacherTests();
}

function renderTeacherTests() {
    const list = document.getElementById('teacherTestsList');
    if (lastTeacherTests.length === 0) {
        list.innerHTML = '<p class="muted">Вы ещё не создали ни одного теста.</p>';
        return;
    }

    list.innerHTML = lastTeacherTests.map(t => `
        <div class="test-item">
            <div class="card-header-row">
                <div>
                    <strong>${t.title}</strong> · Код: <code>${t.shareCode}</code>
                </div>
                <div>
                    <span class="status-pill ${t.status === 'OPEN' ? 'status-open' : 'status-closed'}">${t.status}</span>
                    ${t.status === 'OPEN' ? `<button class="btn btn-danger btn-sm" onclick="closeTest(${t.id})">Закрыть тест</button>` : ''}
                </div>
            </div>
            ${t.results.length === 0
                ? '<p class="muted" style="margin:0;">Пока никто не сдал</p>'
                : t.results.map((r, rIdx) => {
                    const key = `${t.id}_${rIdx}`;
                    const isOpen = expandedAttempts.has(key);
                    return `
                        <div class="attempt-card">
                            <div class="attempt-summary" onclick="toggleAttemptDetails('${key}')">
                                <div>
                                    <strong>${r.studentName}</strong> · Баллы: <strong>${r.score} / ${r.maxScore}</strong>
                                </div>
                                <span class="muted">${isOpen ? '▲ Скрыть ответы' : '▼ Подробнее'}</span>
                            </div>
                            ${isOpen ? `
                                <div class="attempt-details">
                                    ${r.details.map((d, qIdx) => `
                                        <div class="answer-item ${d.correct ? 'answer-correct' : 'answer-wrong'}">
                                            <div><strong>${qIdx + 1}. ${d.questionText}</strong></div>
                                            <div>Ответ ученика: <strong>${d.selectedOptionText}</strong> (${d.correct ? 'Верно' : 'Ошибка'})</div>
                                            ${!d.correct ? `<div class="muted">Правильный ответ: ${d.correctOptionText}</div>` : ''}
                                        </div>
                                    `).join('')}
                                </div>
                            ` : ''}
                        </div>
                    `;
                }).join('')
            }
        </div>
    `).join('');
}

async function closeTest(testId) {
    hideAlert();
    try {
        const updated = await apiFetch(`/api/teacher/tests/${testId}/close`, { method: 'PATCH' });
        showAlert(`HTTP 200 OK: Тест "${updated.title}" закрыт. Новые попытки будут отклоняться сервером.`);
        loadTeacherTests();
    } catch (err) {
        showAlert(err.message, true);
    }
}

// --- КАБИНЕТ УЧЕНИКА ---
async function loadTestForStudent() {
    hideAlert();
    const code = document.getElementById('shareCodeInput').value.trim();
    if (!code) return showAlert('HTTP 400 Bad Request: Введите код теста', true);

    try {
        const test = await apiFetch('/api/student/tests/' + encodeURIComponent(code));
        currentStudentTest = test;

        document.getElementById('studentResultCard').classList.add('hidden');
        document.getElementById('studentQuizContainer').classList.remove('hidden');
        document.getElementById('studentQuizTitle').textContent = test.title;

        const pill = document.getElementById('studentQuizStatus');
        pill.textContent = test.status;
        pill.className = 'status-pill ' + (test.status === 'OPEN' ? 'status-open' : 'status-closed');

        const form = document.getElementById('studentQuizForm');
        form.innerHTML = test.questions.map((q, idx) =>
            '<div class="q-box">' +
                '<strong>' + (idx + 1) + '. ' + q.text + '</strong>' +
                q.options.map(o =>
                    '<div class="option-row">' +
                        '<input type="radio" name="q_' + q.id + '" value="' + o.id + '">' +
                        '<span>' + o.text + '</span>' +
                    '</div>'
                ).join('') +
            '</div>'
        ).join('');
    } catch (err) {
        showAlert(err.message, true);
    }
}

async function submitStudentAttempt() {
    hideAlert();
    if (!currentStudentTest) return;

    const answers = [];
    for (const q of currentStudentTest.questions) {
        const checked = document.querySelector('input[name="q_' + q.id + '"]:checked');
        if (!checked) return showAlert('HTTP 400 Bad Request: Ответьте на все вопросы теста', true);
        answers.push({ questionId: q.id, selectedOptionId: parseInt(checked.value) });
    }

    try {
        const res = await apiFetch('/api/student/tests/' + encodeURIComponent(currentStudentTest.shareCode) + '/submit', {
            method: 'POST',
            body: JSON.stringify({ answers })
        });
        document.getElementById('studentQuizContainer').classList.add('hidden');
        const resCard = document.getElementById('studentResultCard');
        resCard.innerHTML =
            '<h3>Работа сдана!</h3>' +
            '<p>Ваш результат: <strong>' + res.score + ' из ' + res.maxScore + '</strong></p>' +
            '<p class="muted">Ошибки в вопросах: ' + (res.wrongQuestions.join(', ') || 'Нет') + '</p>';
        resCard.classList.remove('hidden');
        showAlert('HTTP 201 Created: Попытка успешно сохранена в базу данных');
    } catch (err) {
        showAlert(err.message, true);
    }
}
