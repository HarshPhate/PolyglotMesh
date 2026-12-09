import React from "react";
import { NavLink } from "react-router-dom";

const NAV = [
  { to: "/", icon: "⊞", label: "Dashboard" },
  { to: "/editor", icon: "✎", label: "Code Editor" },
  { to: "/scripts", icon: "☰", label: "My Scripts" },
  { to: "/history", icon: "⏱", label: "History" },
  { to: "/metrics", icon: "▣", label: "Performance" },
];

export default function Sidebar() {
  return (
    <nav className="sidebar">
      <div className="sidebar-logo">
        PolyglotMesh
        <span>GraalVM Polyglot Runtime</span>
      </div>
      <div className="sidebar-nav">
        {NAV.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === "/"}
            className={({ isActive }) => (isActive ? "active" : "")}
          >
            <span style={{ fontSize: "1rem" }}>{item.icon}</span>
            {item.label}
          </NavLink>
        ))}
      </div>
    </nav>
  );
}
