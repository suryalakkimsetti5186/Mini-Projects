const form = document.getElementById("studentForm");
const studentIdInput = document.getElementById("studentId");
const studentNameInput = document.getElementById("studentName");
const subject1Input = document.getElementById("subject1");
const subject2Input = document.getElementById("subject2");
const subject3Input = document.getElementById("subject3");

const calculateBtn = document.getElementById("calculateBtn");
const submitBtn = document.getElementById("submitBtn");
const resetBtn = document.getElementById("resetBtn");

const formHeading = document.getElementById("formHeading");
const modePill = document.getElementById("modePill");
const previewBox = document.getElementById("previewBox");
const previewAvg = document.getElementById("previewAvg");
const previewStatus = document.getElementById("previewStatus");
const feedbackBanner = document.getElementById("feedbackBanner");

const searchInput = document.getElementById("searchInput");
const tableBody = document.getElementById("studentTableBody");

const statTotal = document.getElementById("statTotal");
const statAverage = document.getElementById("statAverage");
const statEligible = document.getElementById("statEligible");
const statLow = document.getElementById("statLow");

let editingId = null;
let allStudents = [];

function showFeedback(message, type) {
    feedbackBanner.textContent = message;
    feedbackBanner.className = `feedback ${type}`;
}

function clearFeedback() {
    feedbackBanner.textContent = "";
    feedbackBanner.className = "feedback hidden";
}

function showPreview(average, status) {
    previewAvg.textContent = `${Number(average).toFixed(2)}%`;
    previewStatus.textContent = status;
    previewStatus.className = `status-badge ${status === "Eligible" ? "status-eligible" : "status-low"}`;
    previewBox.classList.remove("hidden");
}

function hidePreview() {
    previewBox.classList.add("hidden");
}

function resetFormState() {
    editingId = null;
    form.reset();
    studentIdInput.disabled = false;
    formHeading.textContent = "Add Student Attendance";
    modePill.textContent = "New Entry";
    submitBtn.textContent = "Submit";
    hidePreview();
    clearFeedback();
}

function enterEditMode(student) {
    editingId = student.id;
    studentIdInput.value = student.id;
    studentIdInput.disabled = true;
    studentNameInput.value = student.name;
    subject1Input.value = student.subject1;
    subject2Input.value = student.subject2;
    subject3Input.value = student.subject3;
    formHeading.textContent = `Edit Student #${student.id}`;
    modePill.textContent = "Editing";
    submitBtn.textContent = "Update";
    showPreview(student.totAttendance, student.status);
    clearFeedback();
}

function parseSubjects() {
    const s1 = Number.parseFloat(subject1Input.value);
    const s2 = Number.parseFloat(subject2Input.value);
    const s3 = Number.parseFloat(subject3Input.value);
    if (Number.isNaN(s1) || Number.isNaN(s2) || Number.isNaN(s3)) {
        return null;
    }
    return { subject1: s1, subject2: s2, subject3: s3 };
}

async function extractErrorMessage(response) {
    try {
        const data = await response.json();
        return data.message || "Request failed";
    } catch {
        return "Request failed";
    }
}

async function handleCalculate() {
    clearFeedback();
    const subjects = parseSubjects();
    if (!subjects) {
        showFeedback("Enter valid marks for all three subjects.", "error");
        return;
    }

    try {
        const response = await fetch("/api/students/calculate", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(subjects)
        });
        if (!response.ok) {
            showFeedback(await extractErrorMessage(response), "error");
            return;
        }
        const result = await response.json();
        showPreview(result.average, result.status);
    } catch {
        showFeedback("Unable to reach server to calculate attendance.", "error");
    }
}

async function handleSubmit(event) {
    event.preventDefault();
    clearFeedback();

    const id = Number.parseInt(studentIdInput.value, 10);
    const name = studentNameInput.value.trim();
    const subjects = parseSubjects();

    if (Number.isNaN(id) || !name || !subjects) {
        showFeedback("Please fill all fields with valid values.", "error");
        return;
    }

    const payload = { id, name, ...subjects };
    const isEdit = editingId !== null;
    const url = isEdit ? `/api/students/${editingId}` : "/api/students";
    const method = isEdit ? "PUT" : "POST";

    try {
        const response = await fetch(url, {
            method,
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });

        if (!response.ok) {
            showFeedback(await extractErrorMessage(response), "error");
            return;
        }

        const saved = await response.json();
        resetFormState();
        showFeedback(
            isEdit
                ? `Updated attendance for ${saved.name} (ID ${saved.id}).`
                : `Attendance saved for ${saved.name} (ID ${saved.id}).`,
            "success"
        );
        await loadStudents(searchInput.value);
    } catch {
        showFeedback("Unable to save attendance record.", "error");
    }
}

async function handleDelete(student) {
    clearFeedback();
    try {
        const response = await fetch(`/api/students/${student.id}`, {
            method: "DELETE"
        });
        if (!response.ok) {
            showFeedback(await extractErrorMessage(response), "error");
            return;
        }
        if (editingId === student.id) {
            resetFormState();
        }
        showFeedback(`Deleted record for ${student.name} (ID ${student.id}).`, "success");
        await loadStudents(searchInput.value);
    } catch {
        showFeedback("Unable to delete student record.", "error");
    }
}

function updateStats(students) {
    const total = students.length;
    const eligible = students.filter((s) => s.totAttendance >= 75).length;
    const low = total - eligible;
    const avg = total === 0
        ? 0
        : students.reduce((sum, s) => sum + s.totAttendance, 0) / total;

    statTotal.textContent = String(total);
    statAverage.textContent = `${avg.toFixed(2)}%`;
    statEligible.textContent = String(eligible);
    statLow.textContent = String(low);
}

function createTextCell(text) {
    const td = document.createElement("td");
    td.textContent = text;
    return td;
}

function renderTable(students) {
    tableBody.innerHTML = "";

    if (students.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 8;
        cell.className = "empty-cell";
        cell.textContent = "No attendance records found.";
        row.appendChild(cell);
        tableBody.appendChild(row);
        return;
    }

    for (const student of students) {
        const row = document.createElement("tr");
        row.appendChild(createTextCell(String(student.id)));
        row.appendChild(createTextCell(student.name));
        row.appendChild(createTextCell(`${student.subject1.toFixed(2)}%`));
        row.appendChild(createTextCell(`${student.subject2.toFixed(2)}%`));
        row.appendChild(createTextCell(`${student.subject3.toFixed(2)}%`));
        row.appendChild(createTextCell(`${student.totAttendance.toFixed(2)}%`));

        const statusCell = document.createElement("td");
        const badge = document.createElement("span");
        badge.className = `status-badge ${student.status === "Eligible" ? "status-eligible" : "status-low"}`;
        badge.textContent = student.status;
        statusCell.appendChild(badge);
        row.appendChild(statusCell);

        const actionsCell = document.createElement("td");
        actionsCell.className = "actions-cell";

        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "btn btn-secondary btn-sm";
        editBtn.textContent = "Edit";
        editBtn.addEventListener("click", () => enterEditMode(student));

        const deleteBtn = document.createElement("button");
        deleteBtn.type = "button";
        deleteBtn.className = "btn btn-danger btn-sm";
        deleteBtn.textContent = "Delete";
        deleteBtn.addEventListener("click", () => handleDelete(student));

        actionsCell.appendChild(editBtn);
        actionsCell.appendChild(deleteBtn);
        row.appendChild(actionsCell);

        tableBody.appendChild(row);
    }
}

async function loadStudents(search = "") {
    try {
        const query = search.trim() ? `?search=${encodeURIComponent(search.trim())}` : "";
        const response = await fetch(`/api/students${query}`);
        if (!response.ok) {
            throw new Error("Failed to fetch students");
        }
        const students = await response.json();
        if (!search.trim()) {
            allStudents = students;
            updateStats(allStudents);
        } else {
            const fullResponse = await fetch("/api/students");
            if (fullResponse.ok) {
                allStudents = await fullResponse.json();
                updateStats(allStudents);
            }
        }
        renderTable(students);
    } catch {
        tableBody.innerHTML = "";
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 8;
        cell.className = "empty-cell";
        cell.textContent = "Could not load records. Check that the backend and MySQL database are running.";
        row.appendChild(cell);
        tableBody.appendChild(row);
    }
}

calculateBtn.addEventListener("click", handleCalculate);
form.addEventListener("submit", handleSubmit);
resetBtn.addEventListener("click", resetFormState);
searchInput.addEventListener("input", () => loadStudents(searchInput.value));

document.getElementById("exportCsvBtn").addEventListener("click", () => {
    const query = searchInput.value.trim()
        ? `?search=${encodeURIComponent(searchInput.value.trim())}`
        : "";
    window.location.href = `/api/students/export${query}`;
});

const attendanceView = document.getElementById("attendanceView");
const monitorView = document.getElementById("monitorView");

document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
        const target = btn.dataset.view;
        document.querySelectorAll(".tab-btn").forEach((b) => {
            b.classList.toggle("active", b.dataset.view === target);
        });
        attendanceView.classList.toggle("hidden", target !== "attendanceView");
        monitorView.classList.toggle("hidden", target !== "monitorView");
        if (target === "monitorView") {
            loadMonitorSnapshot();
        }
    });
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
        `${net.totalApiRequests} reqs (${net.sseConnectedClients} SSE)`;
    document.getElementById("monAuditStats").textContent =
        `429 Blocked: ${net.rateLimitedRequests} (limit ${net.maxRequestsPerMinute}/min) • Queue: ${aud.queuedEvents}, Logged: ${aud.processedEvents}`;

    const reqBody = document.getElementById("recentRequestsBody");
    reqBody.innerHTML = "";
    if (snap.recentRequests.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 4;
        cell.className = "empty-cell";
        cell.textContent = "No recent API requests recorded.";
        row.appendChild(cell);
        reqBody.appendChild(row);
    } else {
        for (const r of snap.recentRequests.slice(0, 12)) {
            const row = document.createElement("tr");
            row.appendChild(createTextCell(r.clientIp));
            row.appendChild(createTextCell(`${r.method} ${r.path}`));
            row.appendChild(createTextCell(String(r.status)));
            row.appendChild(createTextCell(`${r.durationMs} ms`));
            reqBody.appendChild(row);
        }
    }

    const logBox = document.getElementById("auditLogOutput");
    logBox.textContent = snap.recentAuditLogs.length > 0
        ? snap.recentAuditLogs.join("\n")
        : "No audit events logged yet.";
}

async function loadMonitorSnapshot() {
    try {
        const res = await fetch("/api/monitor/snapshot");
        if (res.ok) {
            renderMonitorSnapshot(await res.json());
        }
    } catch {
        // ignore transient fetch errors
    }
}

function connectMonitorStream() {
    const sseDot = document.getElementById("sseDot");
    const sseHeaderLabel = document.getElementById("sseHeaderLabel");
    const sseStatusBadge = document.getElementById("sseStatusBadge");

    const source = new EventSource("/api/monitor/stream");
    source.addEventListener("snapshot", (event) => {
        sseDot.classList.remove("offline");
        sseHeaderLabel.textContent = "SSE Live • 75% Threshold";
        sseStatusBadge.textContent = "SSE Live";
        sseStatusBadge.classList.add("connected");
        try {
            renderMonitorSnapshot(JSON.parse(event.data));
        } catch {
            // ignore malformed event payload
        }
    });
    source.addEventListener("attendance-changed", () => {
        loadStudents(searchInput.value);
    });
    source.onerror = () => {
        sseDot.classList.add("offline");
        sseHeaderLabel.textContent = "Reconnecting... • 75% Threshold";
        sseStatusBadge.textContent = "Reconnecting...";
        sseStatusBadge.classList.remove("connected");
    };
}

document.getElementById("refreshMonitorBtn").addEventListener("click", loadMonitorSnapshot);

loadStudents();
connectMonitorStream();
