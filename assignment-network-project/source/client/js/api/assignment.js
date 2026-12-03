import { httpClient } from "./client.js";

export async function createAssignment(payload) {
    return await httpClient("/api/assignments", {
        method: "POST",
        body: JSON.stringify(payload),
    });
}

export async function listAssignmentsByClass(classId) {
    return await httpClient(`/api/assignments/classes/${classId}`);
}

export async function getAssignmentDetail(assignmentId) {
    return await httpClient(`/api/assignments/${assignmentId}`);
}

export async function submitAssignment(assignmentId, fileId) {
    return await httpClient(`/api/assignments/${assignmentId}/submit`, {
        method: "POST",
        body: JSON.stringify({ fileId }),
    });
}

export async function getSubmissions(assignmentId) {
    return await httpClient(`/api/assignments/${assignmentId}/submissions`);
}

export async function gradeSubmission(submissionId, score, feedback) {
    return await httpClient(`/api/assignments/submissions/${submissionId}/grade`, {
        method: "POST",
        body: JSON.stringify({ score, feedback }),
    });
}

export async function uploadAssignmentFile(file, folder = "assignments") {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("folder", folder);
    return await httpClient("/api/files/upload", {
        method: "POST",
        body: formData,
    });
}
