import axios from "axios";

const api = axios.create({ baseURL: "/api" });

export const runCode = (language, code, requestId, isolationMode) =>
  api.post("/execution/run", { requestId, language, code, isolationMode });

export const stopExecution = (requestId) =>
  api.post("/execution/stop", { requestId });

export const runInterop = (payload) =>
  api.post("/execution/interop", payload);

export const getMetrics = (historyLimit = 20) =>
  api.get("/metrics", { params: { historyLimit } });

export const getHistory = (historyLimit = 50) =>
  api.get("/metrics", { params: { historyLimit } });

export const runBenchmark = (language, iterations, code) =>
  api.post("/benchmark", { language, iterations, code });

export const listScripts = () => api.get("/scripts");
export const getScript = (id) => api.get(`/scripts/${id}`);
export const createScript = (payload) => api.post("/scripts", payload);
export const updateScript = (id, payload) => api.put(`/scripts/${id}`, payload);
export const deleteScript = (id) => api.delete(`/scripts/${id}`);
