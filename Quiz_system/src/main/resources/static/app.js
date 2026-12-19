const views = {
    home: document.getElementById("homeView"),
    studentLogin: document.getElementById("studentLoginView"),
    quiz: document.getElementById("quizView"),
    result: document.getElementById("resultView"),
    adminLogin: document.getElementById("adminLoginView"),
    adminPanel: document.getElementById("adminPanelView")
};

const homeNavBtn = document.getElementById("homeNavBtn");
const globalAlert = document.getElementById("globalAlert");

let studentSession = { id: "", name: "", sessionId: "" };
let quizQuestions = [];
let currentIndex = 0;
let selectedAnswers = {};
let quizTimerInterval = null;
let remainingSeconds = 0;
let monitorEventSource = null;

function showAlert(message, type) {
    globalAlert.textContent = message;
    globalAlert.className = `alert ${type}`;
}

function clearAlert() {
    globalAlert.textContent = "";
    globalAlert.className = "alert hidden";
}

function stopQuizTimer() {
    if (quizTimerInterval !== null) {
        clearInterval(quizTimerInterval);
        quizTimerInterval = null;
    }
}

function closeMonitorStream() {
    if (monitorEventSource !== null) {
        monitorEventSource.close();
        monitorEventSource = null;
    }
    const badge = document.getElementById("sseStatusBadge");
    if (badge) {
        badge.textContent = "Disconnected";
        badge.classList.remove("connected");
    }
}

function switchView(target) {
    clearAlert();
    if (target !== "quiz") {
        stopQuizTimer();
    }
    if (target !== "adminPanel") {
        closeMonitorStream();
    }
    for (const [name, el] of Object.entries(views)) {
        el.classList.toggle("hidden", name !== target);
    }
    homeNavBtn.classList.toggle("hidden", target === "home");
}

async function extractError(response) {
    try {
        const data = await response.json();
        return data.message || "Request failed";
    } catch {
        return "Request failed";
    }
}

// Navigation buttons
document.getElementById("openStudentBtn").addEventListener("click", () => switchView("studentLogin"));
document.getElementById("studentBackHomeBtn").addEventListener("click", () => switchView("home"));
document.getElementById("adminBackHomeBtn").addEventListener("click", () => switchView("home"));
homeNavBtn.addEventListener("click", () => switchView("home"));

document.getElementById("openAdminBtn").addEventListener("click", async () => {
    try {
        const res = await fetch("/api/auth/admin/me");
        const data = await res.json();
        if (data.authenticated) {
            openAdminDashboard(data.username);
            return;
        }
    } catch {
        // fallback to login screen
    }
    switchView("adminLogin");
});

// Student Login & Quiz
document.getElementById("studentLoginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const id = document.getElementById("studentIdInput").value.trim();
    const name = document.getElementById("studentNameInput").value.trim();

    if (!id || !name) {
        showAlert("Please fill all fields.", "error");
        return;
    }

    try {
        const startRes = await fetch("/api/quiz/start", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ studentId: id, studentName: name })
        });
        if (!startRes.ok) {
            showAlert(await extractError(startRes), "error");
            return;
        }
        const sessionData = await startRes.json();

        const res = await fetch("/api/quiz/questions");
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        const questions = await res.json();
        if (questions.length === 0) {
            showAlert("No questions are available yet. Ask an admin to add questions.", "error");
            return;
        }

        studentSession = { id, name, sessionId: sessionData.sessionId };
        quizQuestions = questions;
        currentIndex = 0;
        selectedAnswers = {};
        switchView("quiz");
        startQuizTimer(sessionData.remainingSeconds);
        renderQuizQuestion();
    } catch {
        showAlert("Unable to load quiz questions.", "error");
    }
});

function renderQuizQuestion() {
    const q = quizQuestions[currentIndex];
    document.getElementById("quizProgressBadge").textContent =
        `Question ${currentIndex + 1} of ${quizQuestions.length}`;
    document.getElementById("quizStudentBanner").textContent =
        `${studentSession.name} (${studentSession.id})`;
    document.getElementById("quizQuestionText").textContent = q.questionText;

    const pillsContainer = document.getElementById("questionPills");
    pillsContainer.innerHTML = "";
    quizQuestions.forEach((item, idx) => {
        const pill = document.createElement("button");
        pill.type = "button";
        pill.textContent = String(idx + 1);
        pill.className = "q-pill";
        if (selectedAnswers[item.qid]) {
            pill.classList.add("answered");
        }
        if (idx === currentIndex) {
            pill.classList.add("current");
        }
        pill.addEventListener("click", () => {
            currentIndex = idx;
            renderQuizQuestion();
        });
        pillsContainer.appendChild(pill);
    });

    const optionsContainer = document.getElementById("quizOptionsContainer");
    optionsContainer.innerHTML = "";
    const options = [q.option1, q.option2, q.option3, q.option4];
    const currentChoice = selectedAnswers[q.qid] || "";

    options.forEach((optText) => {
        const label = document.createElement("label");
        label.className = "option-item";
        if (currentChoice === optText) {
            label.classList.add("selected");
        }

        const radio = document.createElement("input");
        radio.type = "radio";
        radio.name = `question_${q.qid}`;
        radio.value = optText;
        radio.checked = currentChoice === optText;

        radio.addEventListener("change", () => {
            selectedAnswers[q.qid] = optText;
            renderQuizQuestion();
        });

        const span = document.createElement("span");
        span.textContent = optText;

        label.appendChild(radio);
        label.appendChild(span);
        optionsContainer.appendChild(label);
    });

    document.getElementById("prevQuestionBtn").disabled = currentIndex === 0;
    document.getElementById("nextQuestionBtn").disabled = currentIndex === quizQuestions.length - 1;
}

document.getElementById("prevQuestionBtn").addEventListener("click", () => {
    if (currentIndex > 0) {
        currentIndex--;
        renderQuizQuestion();
    }
});

document.getElementById("nextQuestionBtn").addEventListener("click", () => {
    if (currentIndex < quizQuestions.length - 1) {
        currentIndex++;
        renderQuizQuestion();
    }
});

function formatTimer(seconds) {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function updateTimerBadge() {
    const badge = document.getElementById("quizTimerBadge");
    badge.textContent = formatTimer(remainingSeconds);
    badge.classList.toggle("warning", remainingSeconds <= 30);
}

function startQuizTimer(initialSeconds) {
    stopQuizTimer();
    remainingSeconds = Math.max(0, Number(initialSeconds) || 0);
    updateTimerBadge();
    quizTimerInterval = setInterval(() => {
        if (remainingSeconds <= 1) {
            remainingSeconds = 0;
            updateTimerBadge();
            stopQuizTimer();
            submitQuizAnswers(true);
            return;
        }
        remainingSeconds--;
        updateTimerBadge();
    }, 1000);
}

async function submitQuizAnswers(autoSubmitted = false) {
    clearAlert();
    stopQuizTimer();
    try {
        const res = await fetch("/api/quiz/submit", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                studentId: studentSession.id,
                studentName: studentSession.name,
                sessionId: studentSession.sessionId,
                answers: selectedAnswers
            })
        });

        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }

        const result = await res.json();
        document.getElementById("resStudentId").textContent = result.studentId;
        document.getElementById("resStudentName").textContent = result.name;
        document.getElementById("resScore").textContent = `${result.score} / ${result.totalQuestions}`;
        document.getElementById("resAttempted").textContent = `${result.attemptedQuestions} / ${result.totalQuestions}`;
        document.getElementById("resPercentage").textContent = `${result.percentage.toFixed(2)}%`;
        document.getElementById("resDate").textContent = result.quizDate;
        switchView("result");
        if (autoSubmitted) {
            showAlert("Time expired — your quiz was automatically submitted.", "success");
        }
    } catch {
        showAlert("Failed to submit quiz.", "error");
    }
}

document.getElementById("submitQuizBtn").addEventListener("click", () => submitQuizAnswers(false));

document.getElementById("finishQuizBtn").addEventListener("click", () => {
    document.getElementById("studentLoginForm").reset();
    switchView("home");
});

// Admin Login & Panel
document.getElementById("adminLoginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const username = document.getElementById("adminUserInput").value.trim();
    const password = document.getElementById("adminPassInput").value;

    try {
        const res = await fetch("/api/auth/admin/login", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ username, password })
        });
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        const data = await res.json();
        document.getElementById("adminLoginForm").reset();
        openAdminDashboard(data.username);
    } catch {
        showAlert("Unable to sign in.", "error");
    }
});

function openAdminDashboard(username) {
    document.getElementById("adminUserLabel").textContent = username;
    switchView("adminPanel");
    activateTab("addQuestionTab");
}

function activateTab(tabId) {
    document.querySelectorAll(".tab-btn").forEach((btn) => {
        btn.classList.toggle("active", btn.dataset.tab === tabId);
    });
    document.querySelectorAll(".admin-tab").forEach((tab) => {
        tab.classList.toggle("hidden", tab.id !== tabId);
    });
    if (tabId === "manageQuestionsTab") {
        closeMonitorStream();
        loadAdminQuestions();
    } else if (tabId === "resultsTab") {
        closeMonitorStream();
        loadStudentResults();
    } else if (tabId === "monitorTab") {
        loadMonitorSnapshot();
        connectMonitorStream();
    } else {
        closeMonitorStream();
    }
}

document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => activateTab(btn.dataset.tab));
});

document.getElementById("adminLogoutBtn").addEventListener("click", async () => {
    await fetch("/api/auth/admin/logout", { method: "POST" });
    switchView("home");
});

document.getElementById("addQuestionForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();

    const questionText = document.getElementById("qTextInput").value.trim();
    const option1 = document.getElementById("opt1Input").value.trim();
    const option2 = document.getElementById("opt2Input").value.trim();
    const option3 = document.getElementById("opt3Input").value.trim();
    const option4 = document.getElementById("opt4Input").value.trim();
    const selectedKey = document.getElementById("correctSelect").value;
    const optionMap = { option1, option2, option3, option4 };
    const correctOpt = optionMap[selectedKey] || "";

    try {
        const res = await fetch("/api/admin/questions", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ questionText, option1, option2, option3, option4, correctOpt })
        });
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        document.getElementById("addQuestionForm").reset();
        showAlert("Question saved successfully.", "success");
    } catch {
        showAlert("Failed to save question.", "error");
    }
});

function createCell(text) {
    const td = document.createElement("td");
    td.textContent = text;
    return td;
}

async function loadAdminQuestions() {
    const tbody = document.getElementById("questionsTableBody");
    tbody.innerHTML = "";
    try {
        const res = await fetch("/api/admin/questions");
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        const questions = await res.json();
        if (questions.length === 0) {
            const tr = document.createElement("tr");
            const td = document.createElement("td");
            td.colSpan = 8;
            td.className = "empty-cell";
            td.textContent = "No questions in the database.";
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        for (const q of questions) {
            const tr = document.createElement("tr");
            tr.appendChild(createCell(String(q.qid)));
            tr.appendChild(createCell(q.questionText));
            tr.appendChild(createCell(q.option1));
            tr.appendChild(createCell(q.option2));
            tr.appendChild(createCell(q.option3));
            tr.appendChild(createCell(q.option4));
            tr.appendChild(createCell(q.correctOpt));

            const actionTd = document.createElement("td");
            const delBtn = document.createElement("button");
            delBtn.type = "button";
            delBtn.className = "btn btn-danger btn-sm";
            delBtn.textContent = "Delete";
            delBtn.addEventListener("click", () => deleteQuestionById(q.qid));
            actionTd.appendChild(delBtn);
            tr.appendChild(actionTd);
            tbody.appendChild(tr);
        }
    } catch {
        showAlert("Failed to load questions.", "error");
    }
}

async function deleteQuestionById(qid) {
    clearAlert();
    try {
        const res = await fetch(`/api/admin/questions/${qid}`, { method: "DELETE" });
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        showAlert(`Question #${qid} deleted successfully.`, "success");
        await loadAdminQuestions();
    } catch {
        showAlert("Failed to delete question.", "error");
    }
}

document.getElementById("deleteByIdBtn").addEventListener("click", async () => {
    const raw = document.getElementById("deleteQidInput").value.trim();
    const qid = Number.parseInt(raw, 10);
    if (Number.isNaN(qid) || qid <= 0) {
        showAlert("Enter a valid Question ID.", "error");
        return;
    }
    await deleteQuestionById(qid);
    document.getElementById("deleteQidInput").value = "";
});

document.getElementById("refreshQuestionsBtn").addEventListener("click", loadAdminQuestions);

async function loadStudentResults(studentId = "") {
    const tbody = document.getElementById("resultsTableBody");
    tbody.innerHTML = "";
    try {
        const query = studentId.trim() ? `?studentId=${encodeURIComponent(studentId.trim())}` : "";
        const res = await fetch(`/api/admin/results${query}`);
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        const results = await res.json();
        if (results.length === 0) {
            const tr = document.createElement("tr");
            const td = document.createElement("td");
            td.colSpan = 7;
            td.className = "empty-cell";
            td.textContent = studentId.trim()
                ? `No results found for Student ID "${studentId.trim()}".`
                : "No student quiz results yet.";
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        for (const r of results) {
            const tr = document.createElement("tr");
            tr.appendChild(createCell(r.studentId));
            tr.appendChild(createCell(r.name));
            tr.appendChild(createCell(String(r.score)));
            tr.appendChild(createCell(String(r.totalQuestions)));
            tr.appendChild(createCell(String(r.attemptedQuestions)));
            tr.appendChild(createCell(`${r.percentage.toFixed(2)}%`));
            tr.appendChild(createCell(r.quizDate));
            tbody.appendChild(tr);
        }
    } catch {
        showAlert("Failed to load student results.", "error");
    }
}

document.getElementById("searchResultBtn").addEventListener("click", () => {
    loadStudentResults(document.getElementById("searchStudentIdInput").value);
});

document.getElementById("resetResultSearchBtn").addEventListener("click", () => {
    document.getElementById("searchStudentIdInput").value = "";
    loadStudentResults("");
});

document.getElementById("exportCsvBtn").addEventListener("click", () => {
    const filter = document.getElementById("searchStudentIdInput").value.trim();
    const query = filter ? `?studentId=${encodeURIComponent(filter)}` : "";
    window.location.href = `/api/admin/results/export${query}`;
});

function renderMonitorSnapshot(snap) {
    const os = snap.osMetrics;
    const th = snap.threadMetrics;
    const net = snap.networkMetrics;
    const aud = snap.auditMetrics;

    document.getElementById("monitorOsInfo").textContent =
        `OS: ${os.osName} (${os.osArch}, v${os.osVersion}) • Uptime: ${os.uptimeSeconds}s`;

    const procCpu = os.processCpuPercent >= 0 ? `${os.processCpuPercent}%` : "N/A";
    const sysCpu = os.systemCpuPercent >= 0 ? `${os.systemCpuPercent}%` : "N/A";
    document.getElementById("monCpu").textContent = `JVM ${procCpu} / Sys ${sysCpu}`;
    document.getElementById("monCores").textContent = `${os.availableProcessors} logical CPU cores`;

    const ramText = os.physicalMemoryTotalMb > 0
        ? `${os.physicalMemoryFreeMb}/${os.physicalMemoryTotalMb} MB free RAM`
        : "RAM info N/A";
    document.getElementById("monMemory").textContent = `${os.heapUsedMb}/${os.heapMaxMb} MB Heap`;
    document.getElementById("monDisk").textContent = `${ramText} • Disk ${os.diskUsableGb}/${os.diskTotalGb} GB free`;

    document.getElementById("monThreads").textContent = `${th.liveThreads} live / ${th.peakThreads} peak`;
    const statesSummary = Object.entries(th.threadStates)
        .filter(([, count]) => count > 0)
        .map(([state, count]) => `${state}: ${count}`)
        .join(" | ");
    document.getElementById("monThreadStates").textContent =
        `Daemon: ${th.daemonThreads} • ${statesSummary}`;

    document.getElementById("monNetwork").textContent =
        `${net.totalApiRequests} reqs (${net.sseConnectedAdmins} SSE)`;
    document.getElementById("monAuditStats").textContent =
        `429 Blocked: ${net.rateLimitedRequests} (limit ${net.maxRequestsPerMinute}/min) • Queue: ${aud.queuedEvents}, Logged: ${aud.processedEvents}`;

    const sessionsBody = document.getElementById("activeSessionsBody");
    sessionsBody.innerHTML = "";
    if (snap.activeSessions.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 3;
        td.className = "empty-cell";
        td.textContent = "No active timed quiz sessions.";
        tr.appendChild(td);
        sessionsBody.appendChild(tr);
    } else {
        for (const s of snap.activeSessions) {
            const tr = document.createElement("tr");
            tr.appendChild(createCell(s.sessionId));
            tr.appendChild(createCell(`${s.studentName} (${s.studentId})`));
            tr.appendChild(createCell(formatTimer(s.remainingSeconds)));
            sessionsBody.appendChild(tr);
        }
    }

    const reqBody = document.getElementById("recentRequestsBody");
    reqBody.innerHTML = "";
    if (snap.recentRequests.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 4;
        td.className = "empty-cell";
        td.textContent = "No recent API requests recorded.";
        tr.appendChild(td);
        reqBody.appendChild(tr);
    } else {
        for (const r of snap.recentRequests.slice(0, 12)) {
            const tr = document.createElement("tr");
            tr.appendChild(createCell(r.clientIp));
            tr.appendChild(createCell(`${r.method} ${r.path}`));
            tr.appendChild(createCell(String(r.status)));
            tr.appendChild(createCell(`${r.durationMs} ms`));
            reqBody.appendChild(tr);
        }
    }

    const logBox = document.getElementById("auditLogOutput");
    logBox.textContent = snap.recentAuditLogs.length > 0
        ? snap.recentAuditLogs.join("\n")
        : "No audit events logged yet.";
}

async function loadMonitorSnapshot() {
    try {
        const res = await fetch("/api/admin/monitor/snapshot");
        if (!res.ok) {
            showAlert(await extractError(res), "error");
            return;
        }
        renderMonitorSnapshot(await res.json());
    } catch {
        showAlert("Unable to load monitor metrics.", "error");
    }
}

function connectMonitorStream() {
    closeMonitorStream();
    const badge = document.getElementById("sseStatusBadge");
    badge.textContent = "Connecting...";

    monitorEventSource = new EventSource("/api/admin/monitor/stream");
    monitorEventSource.addEventListener("snapshot", (event) => {
        badge.textContent = "SSE Live";
        badge.classList.add("connected");
        try {
            renderMonitorSnapshot(JSON.parse(event.data));
        } catch {
            // ignore malformed event payload
        }
    });
    monitorEventSource.onerror = () => {
        badge.textContent = "Reconnecting...";
        badge.classList.remove("connected");
    };
}

document.getElementById("refreshMonitorBtn").addEventListener("click", loadMonitorSnapshot);

switchView("home");
