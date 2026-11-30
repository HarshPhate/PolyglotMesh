import React, { useEffect, useState } from "react";
import { listScripts, createScript, updateScript, deleteScript } from "../services/api";

const EMPTY_FORM = { name: "", language: "python", code: "", description: "" };

export default function ScriptsPage() {
  const [scripts, setScripts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);
  const [msg, setMsg] = useState(null);

  const refresh = () =>
    listScripts().then((r) => setScripts(r.data)).finally(() => setLoading(false));

  useEffect(() => { refresh(); }, []);

  const handleSave = async () => {
    setSaving(true);
    setMsg(null);
    try {
      if (editing) {
        await updateScript(editing, form);
      } else {
        await createScript(form);
      }
      setForm(EMPTY_FORM);
      setEditing(null);
      await refresh();
      setMsg({ ok: true, text: "Script saved." });
    } catch (e) {
      setMsg({ ok: false, text: e.response?.data?.message || e.message });
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (s) => {
    setEditing(s.id);
    setForm({ name: s.name, language: s.language, code: s.code, description: s.description || "" });
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this script?")) return;
    await deleteScript(id);
    refresh();
  };

  const handleChange = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }));

  return (
    <>
      <div className="page-header">
        <h1>My Scripts</h1>
        <p>Save and load polyglot scripts from MongoDB</p>
      </div>

      <div className="page-content" style={{ display: "grid", gridTemplateColumns: "1fr 340px", gap: "20px" }}>
        {/* Script list */}
        <div>
          {loading && <div className="state-msg">Loading…</div>}
          {!loading && scripts.length === 0 && <div className="state-msg">No scripts saved yet.</div>}
          {scripts.map((s) => (
            <div key={s.id} className="card" style={{ marginBottom: "10px" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start" }}>
                <div>
                  <span style={{ fontWeight: 600 }}>{s.name}</span>
                  <span className="badge badge-info" style={{ marginLeft: "8px" }}>{s.language}</span>
                </div>
                <div style={{ display: "flex", gap: "6px" }}>
                  <button className="btn btn-secondary" style={{ padding: "4px 10px" }} onClick={() => handleEdit(s)}>Edit</button>
                  <button className="btn btn-danger" style={{ padding: "4px 10px" }} onClick={() => handleDelete(s.id)}>Delete</button>
                </div>
              </div>
              {s.description && <p style={{ color: "var(--text-secondary)", fontSize: "0.8rem", marginTop: "6px" }}>{s.description}</p>}
              <pre style={{ fontFamily: "var(--font-mono)", fontSize: "0.78rem", marginTop: "8px", background: "#111", padding: "8px", borderRadius: "4px", overflow: "auto", maxHeight: "120px" }}>
                {s.code}
              </pre>
            </div>
          ))}
        </div>

        {/* Form */}
        <div className="card" style={{ alignSelf: "start" }}>
          <h3 style={{ marginBottom: "12px", color: "var(--accent)" }}>{editing ? "Edit Script" : "New Script"}</h3>
          {msg && <div style={{ color: msg.ok ? "var(--success)" : "var(--danger)", marginBottom: "10px", fontSize: "0.82rem" }}>{msg.text}</div>}
          <div className="form-group">
            <label>Name *</label>
            <input className="form-control" name="name" value={form.name} onChange={handleChange} placeholder="My Script" />
          </div>
          <div className="form-group">
            <label>Language *</label>
            <select className="form-control" name="language" value={form.language} onChange={handleChange}>
              <option value="python">Python</option>
              <option value="js">JavaScript</option>
              <option value="java">Java</option>
            </select>
          </div>
          <div className="form-group">
            <label>Description</label>
            <input className="form-control" name="description" value={form.description} onChange={handleChange} placeholder="Optional…" />
          </div>
          <div className="form-group">
            <label>Code *</label>
            <textarea className="form-control" name="code" value={form.code} onChange={handleChange} rows={8} placeholder="Paste code here…" />
          </div>
          <div style={{ display: "flex", gap: "8px" }}>
            <button className="btn btn-primary" onClick={handleSave} disabled={saving || !form.name || !form.code}>
              {saving ? "Saving…" : editing ? "Update" : "Create"}
            </button>
            {editing && (
              <button className="btn btn-secondary" onClick={() => { setEditing(null); setForm(EMPTY_FORM); }}>
                Cancel
              </button>
            )}
          </div>
        </div>
      </div>
    </>
  );
}
