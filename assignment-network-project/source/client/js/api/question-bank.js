import { httpClient } from "./client.js";

export async function listQuestionBank(classId, type = "EXAM") {
    return await httpClient(`/api/classes/${classId}/question-bank?type=${encodeURIComponent(type)}`);
}

export async function addQuestionToBank(classId, questionPayload, type = "EXAM") {
    return await httpClient(`/api/classes/${classId}/question-bank?type=${encodeURIComponent(type)}`, {
        method: "POST",
        body: JSON.stringify(questionPayload),
    });
}

export async function addQuestionsBatchToBank(classId, questions, type = "EXAM") {
    return await httpClient(`/api/classes/${classId}/question-bank/batch?type=${encodeURIComponent(type)}`, {
        method: "POST",
        body: JSON.stringify({ questions }),
    });
}

export async function importQuestionBankFile(classId, file, type = "EXAM") {
    const formData = new FormData();
    formData.append("file", file);
    return await httpClient(`/api/classes/${classId}/question-bank/import?type=${encodeURIComponent(type)}`, {
        method: "POST",
        body: formData,
    });
}

export async function deleteQuestionFromBank(classId, questionId) {
    return await httpClient(`/api/classes/${classId}/question-bank/${questionId}`, {
        method: "DELETE",
    });
}

export async function getRandomQuestionsFromBank(classId, count, type = "EXAM") {
    return await httpClient(`/api/classes/${classId}/question-bank/random?type=${encodeURIComponent(type)}&count=${encodeURIComponent(count)}`);
}

export async function getPracticeBankInfo(classId) {
    return await httpClient(`/api/classes/${classId}/question-bank/practice/info`);
}

export async function generatePracticeQuiz(classId, count) {
    return await httpClient(`/api/classes/${classId}/question-bank/practice/generate?count=${encodeURIComponent(count)}`);
}
