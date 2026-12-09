import { useEffect, useMemo, useState, useRef } from 'react'
import './App.css'

const initialCode = {
  javascript: `// Welcome to PolyglotMesh\n// Write JavaScript and press Run\n\nconst message = "Hello from JavaScript!";\nconsole.log(message);\nconsole.log(10 + 20);`,
  python: `# Welcome to PolyglotMesh\n# Write Python and press Run\n\nmessage = "Hello from Python!"\nprint(message)\nprint(10 + 20)`,
  java: `// Welcome to PolyglotMesh\n// Write Java and press Run\n\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println("Hello from Java!");\n        System.out.println(10 + 20);\n    }\n}`,
  c: `// Welcome to PolyglotMesh\n// Write C code here\n\n#include <stdio.h>\n\nint main(void) {\n    printf("Hello from C!\\n");\n    printf("%d\\n", 10 + 20);\n    return 0;\n}`,
  cpp: `// Welcome to PolyglotMesh\n// Write C++ code here\n\n#include <iostream>\nusing namespace std;\n\nint main() {\n    cout << "Hello from C++!" << endl;\n    cout << 10 + 20 << endl;\n    return 0;\n}`,
  csharp: `// Welcome to PolyglotMesh\n// Write C# code here\n\nusing System;\n\nclass Program {\n    static void Main() {\n        Console.WriteLine("Hello from C#!");\n        Console.WriteLine(10 + 20);\n    }\n}`,
  typescript: `// Welcome to PolyglotMesh\n// Write TypeScript code here\n\nconst message: string = "Hello from TypeScript!";\nconsole.log(message);\nconsole.log(10 + 20);`,
}

const languageMeta = {
  javascript: { label: 'JavaScript', ext: 'js', color: '#e9bd4b', short: 'JS' },
  python: { label: 'Python', ext: 'py', color: '#5c9fe6', short: 'PY' },
  java: { label: 'Java', ext: 'java', color: '#e58b58', short: 'J' },
  c: { label: 'C', ext: 'c', color: '#659ad2', short: 'C' },
  cpp: { label: 'C++', ext: 'cpp', color: '#659ad2', short: 'C++' },
  csharp: { label: 'C#', ext: 'cs', color: '#9b75d7', short: 'C#' },
  typescript: { label: 'TypeScript', ext: 'ts', color: '#3178c6', short: 'TS' },
}

const navGroups = [
  { title: 'WORKSPACE', items: [{ id: 'editor', icon: '⌘', label: 'Code Editor' }, { id: 'dashboard', icon: '▦', label: 'Overview' }, { id: 'history', icon: '◷', label: 'Execution History' }] },
  { title: 'INSIGHTS', items: [{ id: 'metrics', icon: '▥', label: 'Performance Metrics' }, { id: 'profile', icon: '◉', label: 'My Profile' }] },
]

function Icon({ children, className = '' }) { return <span aria-hidden="true" className={`icon ${className}`}>{children}</span> }

let projectItemSequence = 0
function createProjectItemId(type) {
  projectItemSequence += 1
  return `${type}-${Date.now()}-${projectItemSequence}`
}


function LanguageDropdown({ language, onLanguageChange }) {
  const [isOpen, setIsOpen] = useState(false)
  const dropdownRef = useRef(null)
  const selectedLanguage = languageMeta[language]

  useEffect(() => {
    function handleOutsideClick(event) {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false)
      }
    }

    function handleEscape(event) {
      if (event.key === 'Escape') setIsOpen(false)
    }

    document.addEventListener('pointerdown', handleOutsideClick)
    document.addEventListener('keydown', handleEscape)
    return () => {
      document.removeEventListener('pointerdown', handleOutsideClick)
      document.removeEventListener('keydown', handleEscape)
    }
  }, [])

  function selectLanguage(key) {
    onLanguageChange(key)
    setIsOpen(false)
  }

  return (
    <div className={`language-dropdown ${isOpen ? 'is-open' : ''}`} ref={dropdownRef}>
      <button
        type="button"
        className="language-dropdown-trigger"
        aria-haspopup="listbox"
        aria-expanded={isOpen}
        aria-label={`Selected language: ${selectedLanguage.label}`}
        onClick={() => setIsOpen((open) => !open)}
      >
        <span className="language-option-dot" style={{ '--language-color': selectedLanguage.color }} />
        <span className="language-dropdown-value">{selectedLanguage.label}</span>
        <svg className="language-dropdown-chevron" viewBox="0 0 16 16" aria-hidden="true">
          <path d="m4 6 4 4 4-4" />
        </svg>
      </button>

      <div className="language-dropdown-menu" role="listbox" aria-label="Choose programming language">
        {Object.entries(languageMeta).map(([key, meta]) => (
          <button
            type="button"
            role="option"
            aria-selected={language === key}
            className={`language-dropdown-option ${language === key ? 'selected' : ''}`}
            key={key}
            onClick={() => selectLanguage(key)}
          >
            <span className="language-option-dot" style={{ '--language-color': meta.color }} />
            <span className="language-option-copy">
              <span className="language-option-name">{meta.label}</span>
              <span className="language-option-extension">.{meta.ext} source file</span>
            </span>
            {language === key && (
              <svg className="language-option-check" viewBox="0 0 16 16" aria-hidden="true">
                <path d="m3 8 3.1 3.1L13 4.5" />
              </svg>
            )}
          </button>
        ))}
      </div>
    </div>
  )
}


function App() {
  const [page, setPage] = useState('editor')
  const [language, setLanguage] = useState('javascript')
  const [codes, setCodes] = useState(initialCode)
  const [output, setOutput] = useState(['Ready. Select a language and run your code.'])
  const [runState, setRunState] = useState('idle')
  const [runs, setRuns] = useState([])
  const [activeTab, setActiveTab] = useState('output')
  const [theme, setTheme] = useState(() => {
    try {
      return window.localStorage.getItem('polyglotmesh-theme') || 'dark'
    } catch {
      return 'dark'
    }
  })
  const [showSettings, setShowSettings] = useState(false)
  const [profile, setProfile] = useState(() => {
    const fallback = { fullName: 'Ganesh Yendluri', username: 'ganesh-yendluri', email: '', bio: 'Developer exploring multi-language programming with PolyglotMesh.', location: '', website: '', avatar: '' }
    try {
      return { ...fallback, ...JSON.parse(window.localStorage.getItem('polyglotmesh-user-profile') || '{}') }
    } catch {
      return fallback
    }
  })
  const [profileDraft, setProfileDraft] = useState(profile)
  const [isEditingProfile, setIsEditingProfile] = useState(false)
  const [projectName, setProjectName] = useState('untitled-project')
  const [toast, setToast] = useState('')
  const [expandedFolders, setExpandedFolders] = useState(['folder-root'])
  const [activeFileId, setActiveFileId] = useState('file-main-js')
  const [projectFiles, setProjectFiles] = useState(() => {
    try {
      const saved = window.localStorage.getItem('polyglotmesh-project-files')
      return saved ? JSON.parse(saved) : {
        folders: [
          { id: 'folder-root', name: 'My Projects', parentId: null },
          { id: 'folder-python', name: 'Python Programs', parentId: 'folder-root' },
          { id: 'folder-java', name: 'Java Programs', parentId: 'folder-root' },
        ],
        files: [
          { id: 'file-main-js', name: 'main.js', language: 'javascript', parentId: 'folder-root', content: initialCode.javascript },
          { id: 'file-hello-py', name: 'hello.py', language: 'python', parentId: 'folder-python', content: initialCode.python },
          { id: 'file-main-java', name: 'Main.java', language: 'java', parentId: 'folder-java', content: initialCode.java },
        ],
      }
    } catch {
      return { folders: [{ id: 'folder-root', name: 'My Projects', parentId: null }], files: [] }
    }
  })

  useEffect(() => {
    try {
      window.localStorage.setItem('polyglotmesh-project-files', JSON.stringify(projectFiles))
    } catch {
      // File changes remain available for the current session if storage is unavailable.
    }
  }, [projectFiles])

  useEffect(() => {
    try {
      window.localStorage.setItem('polyglotmesh-theme', theme)
    } catch {
      // The theme still works for this session if storage is unavailable.
    }
    document.documentElement.dataset.theme = theme
  }, [theme])

  useEffect(() => {
    try {
      window.localStorage.setItem('polyglotmesh-user-profile', JSON.stringify(profile))
    } catch {
      // Profile remains editable for this session if browser storage is unavailable.
    }
  }, [profile])

  function toggleTheme() {
    setTheme((currentTheme) => currentTheme === 'dark' ? 'light' : 'dark')
  }

  const currentMeta = languageMeta[language]
  const executionCount = runs.length
  const averageTime = runs.length ? (runs.reduce((sum, run) => sum + run.time, 0) / runs.length).toFixed(2) : '0.00'
  const successRate = runs.length ? Math.round((runs.filter((run) => run.status === 'Success').length / runs.length) * 100) : 100

  const pageTitle = useMemo(() => ({ editor: 'Code Editor', dashboard: 'Overview', history: 'Execution History', metrics: 'Performance Metrics', profile: 'My Profile' }[page]), [page])

  function notify(message) {
    setToast(message)
    window.setTimeout(() => setToast(''), 2200)
  }

  function handleSaveProfile() {
    const fullName = profileDraft.fullName.trim()
    const username = profileDraft.username.trim().replace(/^@+/, '')
    const email = profileDraft.email.trim()
    const website = profileDraft.website.trim()

    if (!fullName) {
      notify('Please enter your full name')
      return
    }
    if (!username) {
      notify('Please enter a username')
      return
    }
    if (email && !/^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$/.test(email)) {
      notify('Please enter a valid email address')
      return
    }
    if (website && !website.toLowerCase().startsWith('http://') && !website.toLowerCase().startsWith('https://')) {
      notify('Website must start with http:// or https://')
      return
    }

    const updatedProfile = {
      ...profileDraft,
      fullName,
      username,
      email,
      location: profileDraft.location.trim(),
      website,
      bio: profileDraft.bio.trim(),
    }
    setProfile(updatedProfile)
    setProfileDraft(updatedProfile)
    setIsEditingProfile(false)
    notify('Profile saved successfully')
  }

  function toggleFolder(folderId) {
    setExpandedFolders((current) => current.includes(folderId)
      ? current.filter((id) => id !== folderId)
      : [...current, folderId])
  }

  function createFolder(parentId = null) {
    const name = window.prompt('Enter a folder name:')
    if (!name?.trim()) return
    const folder = { id: createProjectItemId('folder'), name: name.trim(), parentId }
    setProjectFiles((current) => ({ ...current, folders: [...current.folders, folder] }))
    if (parentId) setExpandedFolders((current) => [...new Set([...current, parentId])])
    notify(`Folder "${folder.name}" created`)
  }

  function createProjectFile(parentId = null) {
    const suggested = languageMeta[language].ext
    const name = window.prompt(`Enter a file name (for example, program.${suggested}):`)
    if (!name?.trim()) return
    const trimmedName = name.trim()
    const extension = trimmedName.split('.').pop().toLowerCase()
    const languageForFile = ({ py: 'python', java: 'java', js: 'javascript', c: 'c', cpp: 'cpp', cs: 'csharp', ts: 'typescript' })[extension] || null
    if (!languageForFile) {
      notify('Use a supported file extension: .js, .py, .java, .c, .cpp, .cs or .ts')
      return
    }
    const file = {
      id: createProjectItemId('file'),
      name: trimmedName,
      language: languageForFile,
      parentId,
      content: initialCode[languageForFile],
    }
    setProjectFiles((current) => ({ ...current, files: [...current.files, file] }))
    setExpandedFolders((current) => parentId ? [...new Set([...current, parentId])] : current)
    openProjectFile(file)
    notify(`File "${file.name}" created`)
  }

  function openProjectFile(file) {
    setActiveFileId(file.id)
    setLanguage(file.language)
    setCodes((current) => ({ ...current, [file.language]: file.content }))
    setPage('editor')
    setOutput([`${file.name} opened in the editor.`])
    setActiveTab('output')
  }

  function renameProjectItem(item, type) {
    const name = window.prompt(`Rename ${type}:`, item.name)
    if (!name?.trim() || name.trim() === item.name) return
    setProjectFiles((current) => ({
      ...current,
      [type === 'folder' ? 'folders' : 'files']: current[type === 'folder' ? 'folders' : 'files'].map((entry) =>
        entry.id === item.id ? { ...entry, name: name.trim() } : entry),
    }))
    notify(`${type === 'folder' ? 'Folder' : 'File'} renamed`)
  }

  function deleteProjectItem(item, type) {
    const confirmed = window.confirm(`Delete "${item.name}"? This cannot be undone.`)
    if (!confirmed) return
    if (type === 'file') {
      setProjectFiles((current) => ({ ...current, files: current.files.filter((entry) => entry.id !== item.id) }))
      if (activeFileId === item.id) setActiveFileId(null)
    } else {
      const descendantFolderIds = new Set([item.id])
      let changed = true
      while (changed) {
        changed = false
        projectFiles.folders.forEach((folder) => {
          if (descendantFolderIds.has(folder.parentId) && !descendantFolderIds.has(folder.id)) {
            descendantFolderIds.add(folder.id)
            changed = true
          }
        })
      }
      const removedFileIds = projectFiles.files.filter((file) => descendantFolderIds.has(file.parentId)).map((file) => file.id)
      setProjectFiles((current) => ({
        folders: current.folders.filter((folder) => !descendantFolderIds.has(folder.id)),
        files: current.files.filter((file) => !descendantFolderIds.has(file.parentId)),
      }))
      if (removedFileIds.includes(activeFileId)) setActiveFileId(null)
    }
    notify(`${type === 'folder' ? 'Folder' : 'File'} deleted`)
  }

  function saveActiveFileContent(content) {
    setCodes((current) => ({ ...current, [language]: content }))
    if (activeFileId) {
      setProjectFiles((current) => ({
        ...current,
        files: current.files.map((file) => file.id === activeFileId ? { ...file, content } : file),
      }))
    }
  }

  function renderFileTree(parentId = null, depth = 0) {
    const folders = projectFiles.folders.filter((folder) => folder.parentId === parentId)
    const files = projectFiles.files.filter((file) => file.parentId === parentId)
    return (
      <div className="file-tree-level">
        {folders.map((folder) => {
          const isExpanded = expandedFolders.includes(folder.id)
          return (
            <div className="file-tree-group" key={folder.id}>
              <div className="file-tree-row folder-row" style={{ '--tree-depth': depth }}>
                <button className="file-tree-main" onClick={() => toggleFolder(folder.id)} title={folder.name}>
                  <span className={`tree-caret ${isExpanded ? 'expanded' : ''}`}>›</span>
                  <span className="tree-folder-icon" aria-hidden="true">📁</span>
                  <span className="tree-item-name">{folder.name}</span>
                </button>
                <div className="file-tree-actions">
                  <button title="Create a subfolder" aria-label="Create a subfolder" onClick={() => createFolder(folder.id)}>＋</button>
                  <button title="Create a file in this folder" aria-label="Create a file in this folder" onClick={() => createProjectFile(folder.id)}>＋F</button>
                  <button title="Rename folder" aria-label="Rename folder" onClick={() => renameProjectItem(folder, 'folder')}>⋯</button>
                  {folder.id !== 'folder-root' && <button title="Delete folder" aria-label="Delete folder" onClick={() => deleteProjectItem(folder, 'folder')}>×</button>}
                </div>
              </div>
              {isExpanded && <div className="file-tree-children">{renderFileTree(folder.id, depth + 1)}</div>}
            </div>
          )
        })}
        {files.map((file) => (
          <div className={`file-tree-row file-row ${activeFileId === file.id ? 'selected' : ''}`} style={{ '--tree-depth': depth }} key={file.id}>
            <button className="file-tree-main" onClick={() => openProjectFile(file)} title={`Open ${file.name}`}>
              <span className={`tree-file-icon ${file.language}`} aria-hidden="true">{languageMeta[file.language]?.short || 'FILE'}</span>
              <span className="tree-item-name">{file.name}</span>
            </button>
            <div className="file-tree-actions">
              <button title="Rename file" aria-label="Rename file" onClick={() => renameProjectItem(file, 'file')}>⋯</button>
              <button title="Delete file" aria-label="Delete file" onClick={() => deleteProjectItem(file, 'file')}>×</button>
            </div>
          </div>
        ))}
      </div>
    )
  }

  function runCode() {
    setRunState('running')
    setActiveTab('output')
    setOutput(['Preparing demo execution…', `Runtime: ${currentMeta.label}`, 'Executing code…'])
    window.setTimeout(() => {
      const code = codes[language]
      const lines = []
      if (language === 'python') {
        const matches = [...code.matchAll(/print\((.*?)\)/g)]
        matches.forEach((match) => {
          const value = match[1].trim()
          if (/^['"].*['"]$/.test(value)) lines.push(value.slice(1, -1))
          else if (/^\d+\s*[+*-]\s*\d+$/.test(value)) {
            try { lines.push(String(Function(`return ${value}`)())) } catch { lines.push(value) }
          } else lines.push(value)
        })
      } else if (language === 'javascript') {
        const logs = [...code.matchAll(/console\.log\((.*?)\)/g)]
        logs.forEach((match) => {
          const value = match[1].trim()
          if (/^['"].*['"]$/.test(value)) lines.push(value.slice(1, -1))
          else if (/^\d+\s*[+*-]\s*\d+$/.test(value)) {
            try { lines.push(String(Function(`return ${value}`)())) } catch { lines.push(value) }
          } else lines.push(value)
        })
      } else if (language === 'java') {
        const strings = [...code.matchAll(/System\.out\.println\((.*?)\)/g)]
        strings.forEach((match) => {
          const value = match[1].trim()
          if (/^['"].*['"]$/.test(value)) lines.push(value.slice(1, -1))
          else if (/^\d+\s*[+*-]\s*\d+$/.test(value)) {
            try { lines.push(String(Function(`return ${value}`)())) } catch { lines.push(value) }
          } else lines.push(value)
        })
      } else {
        setOutput([`${currentMeta.label} is selected. Connect its compiler/runtime endpoint to enable execution. The editor and file support are ready.`])
        setRunState('idle')
        return
      }
      const time = Number((Math.random() * 7 + 2).toFixed(2))
      const result = lines.length ? lines : ['Program finished with no captured output.']
      setOutput(['Execution completed successfully.', '', ...result, '', `Process finished · ${time} ms`])
      setRuns((old) => [{ id: Date.now(), language: currentMeta.label, time, status: 'Success', date: new Date().toLocaleTimeString() }, ...old])
      setRunState('success')
    }, 650)
  }

  function stopCode() {
    setRunState('idle')
    setOutput(['Execution stopped by user.'])
  }

  function clearOutput() { setOutput([]); notify('Console cleared') }

  return (
    <div className={`app-shell ${theme}`}>
      <aside className="sidebar">
        <div className="brand"><div className="brand-mark" aria-label="PolyglotMesh logo"><span className="brand-mark-primary">P</span><span className="brand-mark-secondary">m</span></div><div className="brand-copy"><strong>PolyglotMesh</strong><small>RUNTIME WORKSPACE</small></div></div>
        <button className="workspace-switch" type="button" aria-label={`Current project: ${projectName}`}><span className="workspace-dot" /><span className="workspace-name">{projectName}</span></button>
        <div className="nav-scroll">
          {navGroups.map((group) => <div className="nav-group" key={group.title}><div className="nav-heading">{group.title}</div>{group.items.map((item) => <button key={item.id} className={`nav-item ${page === item.id ? 'active' : ''}`} onClick={() => setPage(item.id)}><Icon>{item.icon}</Icon>{item.label}{item.id === 'editor' && <span className="nav-live" />}</button>)}</div>)}
          <section className="my-files-section" aria-label="My Files">
            <div className="my-files-heading">
              <span>EXPLORER</span>
              <span className="my-files-heading-caption">MY FILES</span>
            </div>
            <div className="my-files-toolbar">
              <button type="button" onClick={() => createProjectFile(null)} title="Create a new program file">
                <span aria-hidden="true">＋</span> New File
              </button>
              <button type="button" onClick={() => createFolder(null)} title="Create a new folder">
                <span aria-hidden="true">＋</span> New Folder
              </button>
            </div>
            <div className="my-files-tree">
              {projectFiles.folders.length === 0 && projectFiles.files.length === 0
                ? <div className="file-tree-empty">No files yet. Create a folder or file to get started.</div>
                : renderFileTree()}
            </div>
            <p className="my-files-note"><span className="storage-status-dot" /> Saved in this browser</p>
          </section>
        </div>
        <div className="sidebar-bottom"><button className="nav-item" onClick={() => setShowSettings(true)}><Icon>⚙</Icon> Settings</button><button className="profile profile-trigger" type="button" onClick={() => setPage('profile')}><div className="avatar">{profile.avatar ? <img src={profile.avatar} alt="" /> : (profile.fullName.trim()[0] || 'G').toUpperCase()}</div><div><strong>{profile.fullName || 'Your name'}</strong><small>@{profile.username || 'username'}</small></div><span className="more">•••</span></button></div>
      </aside>

      <main className={`main-area ${page === 'editor' ? 'editor-page' : ''}`}>
        <header className="topbar"><div className="breadcrumbs"><span>Workspace</span><b>/</b><strong>{pageTitle}</strong></div><div className="top-actions"><div className="connection"><span className="status-dot"/> All systems operational</div><button className="icon-button theme-toggle" type="button" title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} mode`} aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} mode`} aria-pressed={theme === 'light'} onClick={toggleTheme}><span aria-hidden="true">{theme === 'dark' ? '☀' : '☾'}</span></button><button className="icon-button" title="Settings" onClick={() => setShowSettings(true)}>⚙</button><button className="avatar small-avatar avatar-button" type="button" title="Open profile" onClick={() => setPage('profile')}>{profile.avatar ? <img src={profile.avatar} alt="Profile" /> : (profile.fullName.trim()[0] || 'G').toUpperCase()}</button></div></header>

        {page === 'editor' && <>
          <section className="page-heading editor-heading"><div><div className="eyebrow">DEVELOPMENT ENVIRONMENT</div><h1>Code Editor</h1><p>Write, run and inspect programs across multiple languages.</p></div><div className="heading-actions"><span className="autosave"><span className="status-dot"/> All changes saved</span><button className="secondary-button" onClick={() => notify('Share link copied (demo)')}>↗ Share</button></div></section>
          <section className="editor-toolbar"><div className="file-label"><span className="file-icon">▣</span><span>{projectName}</span><span className="slash">/</span><strong>{projectFiles.files.find((file) => file.id === activeFileId)?.name || `main.${currentMeta.ext}`}</strong><span className="unsaved-dot" /></div><div className="toolbar-right"><span className="runtime-label"><span className="status-dot"/> Runtime preview</span><button className="secondary-button compact" onClick={() => { setCodes({ ...codes, [language]: initialCode[language] }); notify('Starter code restored') }}>↺ Reset</button><button className="run-button" onClick={runCode} disabled={runState === 'running'}><span>▶</span> {runState === 'running' ? 'Running…' : 'Run Code'}</button><button className="stop-button" onClick={stopCode} disabled={runState !== 'running'}>■</button></div></section>
          <section className="language-toolbar" aria-label="Editor language selection">
            <div className="language-picker">
              <label className="language-picker-label" htmlFor="editor-language">Language</label>
              <LanguageDropdown
                language={language}
                onLanguageChange={(selectedLanguage) => {
                  setLanguage(selectedLanguage)
                  setActiveTab('output')
                  setOutput([`Ready. ${languageMeta[selectedLanguage].label} selected.`])
                }}
              />
            </div>
            <span className="language-toolbar-spacer" />
            
          </section>
          <div className="workspace-grid"><section className="code-panel"><div className="panel-title"><div><span className="panel-dot"/> {projectFiles.files.find((file) => file.id === activeFileId)?.name || `main.${currentMeta.ext}`}</div><div className="panel-tools"><span>⌘</span><button onClick={() => { navigator.clipboard?.writeText(codes[language]); notify('Code copied') }} title="Copy code">▢</button><button onClick={() => setCodes({ ...codes, [language]: '' })} title="Clear editor">⌫</button></div></div><div className="code-editor"><div className="line-numbers">{codes[language].split('\n').map((_, i) => <span key={i}>{i + 1}</span>)}</div><textarea aria-label="Code editor" spellCheck="false" value={codes[language]} onChange={(event) => saveActiveFileContent(event.target.value)} /></div><div className="editor-footer"><span>● {runState === 'running' ? 'Executing' : 'Ready'}</span><span>Ln {codes[language].split('\n').length}, Col 1</span></div></section>
            <section className="console-panel"><div className="console-header"><div className="console-tabs"><button className={activeTab === 'output' ? 'active' : ''} onClick={() => setActiveTab('output')}>Output</button><button className={activeTab === 'problems' ? 'active' : ''} onClick={() => setActiveTab('problems')}>Problems <span className="problem-count">0</span></button><button className={activeTab === 'terminal' ? 'active' : ''} onClick={() => setActiveTab('terminal')}>Terminal</button></div><button className="clear-button" onClick={clearOutput}>Clear console</button></div><div className="console-content">{activeTab === 'output' ? output.map((line, index) => <div className={`output-line ${index === 0 && line.includes('successfully') ? 'success-line' : ''}`} key={`${line}-${index}`}>{line || '\u00a0'}</div>) : activeTab === 'problems' ? <div className="empty-state"><span>✓</span><strong>No problems detected</strong><small>Diagnostics will appear here.</small></div> : <div className="output-line">$ PolyglotMesh terminal ready (demo)</div>}</div><div className="console-status"><span><span className="status-dot"/> {runState === 'running' ? 'Running' : 'Idle'}</span><span>Frontend demo · Mock execution</span></div></section></div>
          <section className="bottom-stats"><div className="stat-card"><span className="stat-icon blue">◷</span><div><small>Last execution</small><strong>{runs[0] ? `${runs[0].time} ms` : '—'}</strong></div></div><div className="stat-card"><span className="stat-icon purple">▣</span><div><small>Memory used</small><strong>{runs.length ? '24.8 MB' : '—'}</strong></div></div><div className="stat-card"><span className="stat-icon green">✓</span><div><small>Execution status</small><strong>{runState === 'success' ? 'Successful' : runState === 'running' ? 'Running' : 'Waiting'}</strong></div></div><div className="stat-card"><span className="stat-icon amber">⌁</span><div><small>Runtime</small><strong>Runtime preview</strong></div></div></section>
        </>}

        {page === 'dashboard' && <><section className="page-heading dashboard-heading"><div><div className="eyebrow">WORKSPACE SUMMARY</div><h1>Overview</h1><p>Welcome back. Here's what's happening in your workspace.</p></div><button className="run-button" onClick={() => setPage('editor')}>Open Editor →</button></section><div className="dashboard-grid overview-animated-grid"><div className="overview-card accent-card"><div className="card-kicker">ACTIVE WORKSPACE</div><h2>{projectName}</h2><p>Your multi-language development environment is ready.</p><div className="language-pills">{Object.keys(languageMeta).map((key) => <span key={key}><i style={{ background: languageMeta[key].color }}/>{languageMeta[key].label}</span>)}</div><button className="light-button" onClick={() => setPage('editor')}>Continue coding →</button></div><div className="metric-tile"><small>Total executions</small><strong>{executionCount}</strong><span>Across all languages</span></div><div className="metric-tile"><small>Average execution</small><strong>{averageTime} <em>ms</em></strong><span>Runtime duration</span></div><div className="metric-tile"><small>Success rate</small><strong>{successRate}%</strong><span>Successful runs</span></div><div className="content-card recent-card"><div className="card-header"><h3>Recent executions</h3><button onClick={() => setPage('history')}>View history →</button></div>{runs.length ? runs.slice(0, 5).map((run) => <div className="history-row" key={run.id}><span className="history-language">{run.language.slice(0, 2).toUpperCase()}</span><div><strong>{run.language} execution</strong><small>{run.date}</small></div><span className="success-tag">{run.status}</span><b>{run.time} ms</b></div>) : <div className="empty-state"><span>⌘</span><strong>No executions yet</strong><small>Run your first program in the Code Editor.</small><button className="secondary-button" onClick={() => setPage('editor')}>Open editor</button></div>}</div><div className="content-card runtime-overview"><div className="card-header"><h3>Runtime environment</h3><span className="ready-pill">● Ready</span></div><div className="runtime-detail"><span>Execution engine</span><strong>GraalVM Polyglot</strong></div><div className="runtime-detail"><span>Execution isolation</span><strong>Backend integration pending</strong></div><div className="runtime-detail"><span>Supported interfaces</span><strong>7 languages</strong></div><small className="muted-note">Runtime details shown here are illustrative until connected to the backend.</small></div></div></>}

        {page === 'history' && <><section className="page-heading history-page-heading"><div><div className="eyebrow">ACTIVITY</div><h1>Execution History</h1><p>Review recent program runs in this workspace.</p></div><button className="secondary-button" onClick={() => { setRuns([]); notify('Local history cleared') }}>Clear history</button></section><section className="content-card table-card history-animated-card"><div className="table-head"><h3>Recent runs</h3><span>{runs.length} executions</span></div>{runs.length ? <table><thead><tr><th>LANGUAGE</th><th>DATE / TIME</th><th>DURATION</th><th>STATUS</th></tr></thead><tbody>{runs.map((run) => <tr key={run.id}><td><span className="history-language">{run.language.slice(0, 2).toUpperCase()}</span>{run.language}</td><td>{run.date}</td><td>{run.time} ms</td><td><span className="success-tag">{run.status}</span></td></tr>)}</tbody></table> : <div className="empty-state"><span>◷</span><strong>No execution history</strong><small>Your completed code runs will appear here.</small><button className="secondary-button" onClick={() => setPage('editor')}>Go to editor</button></div>}</section></>}

        {page === 'metrics' && <><section className="page-heading metrics-page-heading"><div><div className="eyebrow">RUNTIME OBSERVABILITY</div><h1>Performance Metrics</h1><p>Inspect execution duration, memory and runtime health.</p></div><span className="demo-label">DEMO DATA</span></section><div className="metric-summary metrics-summary-grid"><div className="metric-tile"><small>Executions</small><strong>{executionCount}</strong><span>Current session</span></div><div className="metric-tile"><small>Average duration</small><strong>{averageTime} <em>ms</em></strong><span>Across recorded runs</span></div><div className="metric-tile"><small>Success rate</small><strong>{successRate}%</strong><span>Current session</span></div><div className="metric-tile"><small>Peak memory</small><strong>{runs.length ? '24.8' : '—'} <em>MB</em></strong><span>Illustrative measurement</span></div></div><div className="content-card chart-card metrics-chart-card"><div className="card-header"><div><h3>Execution performance</h3><small className="muted-note">Recent local runs · illustrative chart</small></div><span className="chart-legend"><i/> Duration (ms)</span></div><div className="chart-area"><div className="chart-y"><span>10 ms</span><span>7.5 ms</span><span>5 ms</span><span>2.5 ms</span><span>0</span></div><div className="chart-plot"><div className="chart-gridlines"><i/><i/><i/><i/><i/></div><div className="bars">{(runs.length ? runs.slice(0, 8).reverse() : [{ time: 3.2 }, { time: 5.8 }, { time: 4.1 }, { time: 7.2 }, { time: 3.9 }]).map((run, i) => <div className="bar-column" key={i}><div className="bar" style={{ height: `${Math.min(run.time * 10, 95)}%` }} /><small>{runs.length ? `Run ${i + 1}` : `Sample ${i + 1}`}</small></div>)}</div></div></div><p className="chart-footnote">Connect the backend metrics API to replace these illustrative values with actual GraalVM measurements.</p></div></>}
        {page === 'profile' && <>
          <section className="page-heading profile-page-heading"><div><div className="eyebrow">ACCOUNT</div><h1>My Profile</h1><p>Manage your public developer information and workspace identity.</p></div>{!isEditingProfile ? <button className="run-button" onClick={() => { setProfileDraft(profile); setIsEditingProfile(true) }}>✎ Edit profile</button> : <div className="profile-heading-actions"><button className="secondary-button" onClick={() => { setProfileDraft(profile); setIsEditingProfile(false) }}>Cancel</button><button className="run-button" onClick={handleSaveProfile}>Save changes</button></div>}</section>
          <section className="profile-hero content-card"><div className="profile-avatar-large">{profile.avatar ? <img src={profile.avatar} alt="Profile" /> : (profile.fullName.trim()[0] || 'G').toUpperCase()}</div><div className="profile-hero-copy"><span className="profile-status"><i/> LOCAL DEVELOPER PROFILE</span><h2>{profile.fullName || 'Your name'}</h2><p>@{profile.username || 'username'}{profile.email ? ` · ${profile.email}` : ''}</p><span className="profile-member-note">PolyglotMesh workspace member</span></div><div className="profile-hero-stat"><strong>{executionCount}</strong><span>Executions this session</span></div></section>
          <div className="profile-content-grid"><section className="content-card profile-details-card"><div className="card-header"><div><h3>Personal information</h3><small className="muted-note">Your developer identity</small></div><span className="profile-lock-label">{isEditingProfile ? 'EDITING' : 'LOCAL'}</span></div>
            {isEditingProfile ? <div className="profile-form">
              <label>Full name<input value={profileDraft.fullName} required maxLength={80} autoComplete="name" onChange={(e) => setProfileDraft({ ...profileDraft, fullName: e.target.value })} placeholder="Enter your full name" /></label>
              <label>Username<input value={profileDraft.username} required maxLength={30} autoComplete="username" onChange={(e) => setProfileDraft({ ...profileDraft, username: e.target.value })} placeholder="your-username" /></label>
              <label>Email address<input type="email" value={profileDraft.email} maxLength={120} autoComplete="email" onChange={(e) => setProfileDraft({ ...profileDraft, email: e.target.value })} placeholder="you@example.com" /></label>
              <label>Location<input value={profileDraft.location} maxLength={100} autoComplete="address-level2" onChange={(e) => setProfileDraft({ ...profileDraft, location: e.target.value })} placeholder="City, Country" /></label>
              <label>Website<input value={profileDraft.website} maxLength={200} autoComplete="url" onChange={(e) => setProfileDraft({ ...profileDraft, website: e.target.value })} placeholder="https://your-portfolio.com" /></label>
              <label className="profile-bio-field">About me<textarea rows="4" maxLength="240" value={profileDraft.bio} onChange={(e) => setProfileDraft({ ...profileDraft, bio: e.target.value })} placeholder="Tell other developers about yourself" /><small>{profileDraft.bio.length}/240 characters</small></label>
              <label className="profile-avatar-upload">Profile picture<input type="file" accept="image/png,image/jpeg,image/webp" onChange={(e) => { const file = e.target.files?.[0]; if (!file) return; if (file.size > 2 * 1024 * 1024) { notify('Choose an image smaller than 2 MB'); e.target.value = ''; return } const reader = new FileReader(); reader.onload = () => setProfileDraft((current) => ({ ...current, avatar: String(reader.result) })); reader.readAsDataURL(file) }} /><small>PNG, JPG or WebP · up to 2 MB</small></label>
              {profileDraft.avatar && <button className="remove-avatar-button" type="button" onClick={() => setProfileDraft({ ...profileDraft, avatar: '' })}>Remove profile picture</button>}
            </div> : <div className="profile-info-list"><div><span>Full name</span><strong>{profile.fullName || 'Not added'}</strong></div><div><span>Username</span><strong>@{profile.username || 'Not added'}</strong></div><div><span>Email address</span><strong>{profile.email || 'Not added'}</strong></div><div><span>Location</span><strong>{profile.location || 'Not added'}</strong></div><div><span>Website</span><strong>{profile.website || 'Not added'}</strong></div><div className="profile-about-row"><span>About me</span><p>{profile.bio || 'No bio added yet.'}</p></div></div>}
          </section><aside className="profile-side-column"><section className="content-card profile-stats-card"><div className="card-header"><h3>Workspace activity</h3></div><div className="profile-stat-row"><span>Code executions</span><strong>{executionCount}</strong></div><div className="profile-stat-row"><span>Languages available</span><strong>7</strong></div><div className="profile-stat-row"><span>Successful runs</span><strong>{runs.filter((run) => run.status === 'Success').length}</strong></div><div className="profile-stat-row"><span>Appearance</span><strong>{theme === 'dark' ? 'Dark' : 'Light'} mode</strong></div></section><section className="content-card profile-preferences-card"><div className="card-header"><h3>Quick preferences</h3></div><div className="profile-preference-item"><div><strong>Workspace theme</strong><small>Choose your editor appearance</small></div><button className="secondary-button compact" onClick={toggleTheme}>{theme === 'dark' ? '☀ Light' : '☾ Dark'}</button></div><div className="profile-preference-item"><div><strong>Workspace settings</strong><small>Manage project and preferences</small></div><button className="secondary-button compact" onClick={() => setShowSettings(true)}>Open</button></div></section></aside></div>
        </>}

      </main>

      {showSettings && <div className="modal-backdrop" onClick={() => setShowSettings(false)}><section className="settings-modal" onClick={(event) => event.stopPropagation()}><div className="modal-header"><div><div className="eyebrow">PREFERENCES</div><h2>Workspace settings</h2></div><button className="icon-button" onClick={() => setShowSettings(false)}>×</button></div><label>Project name<input value={projectName} onChange={(event) => setProjectName(event.target.value)} /></label><label>Appearance<select value={theme} onChange={(event) => setTheme(event.target.value)}><option value="dark">Dark</option><option value="light">Light</option></select></label><div className="helper-text">Your appearance preference is saved in this browser and applies across workspace pages.</div><button className="run-button full-button" onClick={() => { setShowSettings(false); notify('Settings applied') }}>Save settings</button></section></div>}
      {toast && <div className="toast">✓ {toast}</div>}
    </div>
  )
}

export default App
