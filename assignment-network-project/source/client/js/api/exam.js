import { httpClient } from "./client.js";

export async function createExam(payload) {
    return await httpClient("/api/exams", {
        method: "POST",
        body: JSON.stringify(payload),
    });
}

export async function previewExamFile(file) {
    const formData = new FormData();
    formData.append("file", file);
    return await httpClient("/api/exams/preview-file", {
        method: "POST",
        body: formData,
    });
}

export async function listExamsByClass(classId) {
    return await httpClient(`/api/exams/classes/${classId}`);
}

export async function startExam(examId) {
    return await httpClient(`/api/exams/${examId}/start`, {
        method: "POST",
    });
}

export async function saveDraft(examId, questionId, selectedOptionId) {
    return await httpClient(`/api/exams/${examId}/draft`, {
        method: "POST",
        body: JSON.stringify({ questionId, selectedOptionId }),
    });
}

export async function reportViolation(examId, violationType, details) {
    return await httpClient(`/api/exams/${examId}/violation`, {
        method: "POST",
        body: JSON.stringify({ violationType, details }),
    });
}

export async function submitExam(examId) {
    return await httpClient(`/api/exams/${examId}/submit`, {
        method: "POST",
    });
}

export async function getExamStatistics(examId) {
    return await httpClient(`/api/exams/${examId}/statistics`);
}

export async function getMyExamReview(examId) {
    return await httpClient(`/api/exams/${examId}/my-review`);
}

export async function getTeacherExamDetail(examId) {
    return await httpClient(`/api/exams/${examId}/teacher-detail`);
}

export async function downloadExamCsv(examId) {
    const blob = await httpClient(`/api/exams/${examId}/export-csv`);
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `ket_qua_thi_${examId}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
}
