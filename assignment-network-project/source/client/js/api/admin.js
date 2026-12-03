import { httpClient } from "./client.js";

export async function getAdminStats() {
    return await httpClient("/api/admin/stats");
}

export async function listAdminUsers() {
    return await httpClient("/api/admin/users");
}

export async function createAdminUser(payload) {
    return await httpClient("/api/admin/users", {
        method: "POST",
        body: JSON.stringify(payload),
    });
}

export async function updateAdminUserRole(userId, role) {
    return await httpClient(`/api/admin/users/${userId}/role`, {
        method: "PUT",
        body: JSON.stringify({ role }),
    });
}

export async function updateAdminUserStatus(userId, status) {
    return await httpClient(`/api/admin/users/${userId}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status }),
    });
}
