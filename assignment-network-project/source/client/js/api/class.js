import { httpClient } from "./client.js";

export async function listClasses() {
    return await httpClient("/api/classes");
}

export async function getClassDetail(classId) {
    return await httpClient(`/api/classes/${classId}`);
}

export async function createClass(name, description) {
    return await httpClient("/api/classes", {
        method: "POST",
        body: JSON.stringify({ name, description }),
    });
}

export async function updateClass(classId, name, description) {
    return await httpClient(`/api/classes/${classId}`, {
        method: "PUT",
        body: JSON.stringify({ name, description }),
    });
}

export async function joinClass(code) {
    return await httpClient("/api/classes/join", {
        method: "POST",
        body: JSON.stringify({ code }),
    });
}

export async function toggleEnrollment(classId) {
    return await httpClient(`/api/classes/${classId}/toggle-enrollment`, {
        method: "POST",
    });
}

export async function removeStudent(classId, studentId) {
    return await httpClient(`/api/classes/${classId}/students/${studentId}`, {
        method: "DELETE",
    });
}
