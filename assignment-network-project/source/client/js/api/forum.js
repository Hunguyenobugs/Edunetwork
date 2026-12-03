import { httpClient } from "./client.js";

export async function createPost(data) {
    return httpClient("/api/forum/posts", {
        method: "POST",
        body: JSON.stringify(data)
    });
}

export async function listPosts(params = {}) {
    const qs = new URLSearchParams();
    if (params.classId) qs.append("classId", params.classId);
    if (params.page !== undefined) qs.append("page", params.page);
    if (params.size !== undefined) qs.append("size", params.size);
    const query = qs.toString();
    return httpClient(`/api/forum/posts${query ? `?${query}` : ""}`);
}

export async function getPost(id) {
    return httpClient(`/api/forum/posts/${id}`);
}

export async function addComment(postId, data) {
    return httpClient(`/api/forum/posts/${postId}/comments`, {
        method: "POST",
        body: JSON.stringify(data)
    });
}

export async function togglePinPost(id) {
    return httpClient(`/api/forum/posts/${id}/toggle-pin`, {
        method: "POST"
    });
}

export async function deletePost(id) {
    return httpClient(`/api/forum/posts/${id}`, {
        method: "DELETE"
    });
}

export async function uploadForumFile(file) {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("folder", "forum");
    return httpClient("/api/files/upload", {
        method: "POST",
        body: formData
    });
}
