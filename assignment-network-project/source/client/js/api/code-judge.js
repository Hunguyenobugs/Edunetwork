import { API_BASE_URL } from "../config.js";
import { httpClient, getAccessToken, setAccessToken } from "./client.js";

export async function createCodeExam(payload) {
    return await httpClient("/api/code-judge/exams", {
        method: "POST",
        body: JSON.stringify(payload),
    });
}

export async function listCodeExamsByClass(classId) {
    return await httpClient(`/api/code-judge/classes/${classId}/exams`);
}

export async function getCodeExamDetail(examId) {
    return await httpClient(`/api/code-judge/exams/${examId}`);
}

export async function finishCodeExam(examId) {
    return await httpClient(`/api/code-judge/exams/${examId}/finish`, {
        method: "POST",
    });
}

export async function reportCodeExamViolation(examId, violationType, details) {
    return await httpClient(`/api/code-judge/exams/${examId}/violation`, {
        method: "POST",
        body: JSON.stringify({ violationType, details }),
    });
}

export async function getCodeExamStatistics(examId) {
    return await httpClient(`/api/code-judge/exams/${examId}/statistics`);
}

export async function downloadCodeExamCsv(examId) {
    const blob = await httpClient(`/api/code-judge/exams/${examId}/export-csv`);
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `ket_qua_thi_code_${examId}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
}

export async function createCodeProblem(payload) {
    return await httpClient("/api/code-judge/problems", {
        method: "POST",
        body: JSON.stringify(payload),
    });
}

export async function listCodeProblemsByClass(classId) {
    return await httpClient(`/api/code-judge/classes/${classId}/problems`);
}

export async function getCodeProblemDetail(problemId) {
    return await httpClient(`/api/code-judge/problems/${problemId}`);
}

export async function listCodeSubmissions(problemId) {
    return await httpClient(`/api/code-judge/problems/${problemId}/submissions`);
}

export async function reportCodeViolation(problemId, violationType, details) {
    return await httpClient(`/api/code-judge/problems/${problemId}/violation`, {
        method: "POST",
        body: JSON.stringify({ violationType, details }),
    });
}

export async function submitCodeStream(problemId, language, sourceCode, handlers = {}) {
    const base = (API_BASE_URL || "").replace(/\/+$/, "");
    const doFetch = async (token) => fetch(`${base}/api/code-judge/problems/${problemId}/submit-stream`, {
        method: "POST",
        credentials: "include",
        headers: {
            "Content-Type": "application/json",
            "Accept": "text/event-stream",
            ...(token ? { "Authorization": `Bearer ${token}` } : {})
        },
        body: JSON.stringify({ language, sourceCode })
    });

    let response = await doFetch(getAccessToken());

    if (response.status === 401 || response.status === 403) {
        try {
            const refreshRes = await fetch(`${base}/api/auth/refresh`, {
                method: "POST",
                credentials: "include",
            });
            if (refreshRes.ok) {
                const refreshData = await refreshRes.json();
                setAccessToken(refreshData.accessToken);
                response = await doFetch(refreshData.accessToken);
            }
        } catch (e) {}
    }

    if (!response.ok) {
        let msg = `HTTP ${response.status}`;
        try {
            const errJson = await response.json();
            msg = errJson.message || msg;
        } catch (e) {}
        throw new Error(msg);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder("utf-8");
    let buffer = "";

    while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });

        const frames = buffer.split("\n\n");
        buffer = frames.pop() || "";

        for (const frame of frames) {
            if (!frame.trim()) continue;
            let eventName = "message";
            const dataLines = [];
            for (const line of frame.split("\n")) {
                if (line.startsWith("event:")) {
                    eventName = line.slice(6).trim();
                } else if (line.startsWith("data:")) {
                    dataLines.push(line.slice(5).trim());
                }
            }
            const rawData = dataLines.join("\n");
            let parsed = rawData;
            try { parsed = JSON.parse(rawData); } catch (e) {}

            if (eventName === "status" && handlers.onStatus) handlers.onStatus(parsed);
            else if (eventName === "compile" && handlers.onCompile) handlers.onCompile(parsed);
            else if (eventName === "testcase" && handlers.onTestCase) handlers.onTestCase(parsed);
            else if (eventName === "done" && handlers.onDone) handlers.onDone(parsed);
            else if (eventName === "error" && handlers.onError) handlers.onError(parsed);
        }
    }
}
