import { httpClient } from "./client.js";

export async function openConversation(classId, peerUserId) {
    return await httpClient("/api/chat/conversations", {
        method: "POST",
        body: JSON.stringify({ classId, peerUserId }),
    });
}

export async function listConversations(classId) {
    return await httpClient(`/api/chat/classes/${classId}/conversations`);
}

export async function getMessages(conversationId, page = 0, size = 30) {
    return await httpClient(`/api/chat/conversations/${conversationId}/messages?page=${page}&size=${size}`);
}

export async function sendMessage(conversationId, content, attachmentFileId = null) {
    return await httpClient("/api/chat/messages", {
        method: "POST",
        body: JSON.stringify({ conversationId, content, attachmentFileId }),
    });
}

export async function markRead(conversationId) {
    return await httpClient(`/api/chat/conversations/${conversationId}/read`, {
        method: "POST",
    });
}

export async function uploadChatFile(file) {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("folder", "chat");
    return await httpClient("/api/files/upload", {
        method: "POST",
        body: formData,
    });
}
