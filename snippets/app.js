/**
 * PORTFOLIO SNIPPET: License Generator — SPA frontend (vanilla JavaScript)
 *
 * Demonstrates:
 * - Single-page application with vanilla JS (no framework)
 * - Client-side routing via history.pushState
 * - Dynamic form generation from uploaded license files
 * - File upload with MIME type validation (blocks executables/scripts)
 * - CSRF token handling for secure form submission
 * - Search/filter/sort UI with real-time client-side filtering
 * - Prefill logic that maps .properties keys to camelCase form fields
 */

// --- SPA Router ---

window.addEventListener('DOMContentLoaded', () => loadPage('landingView.html'));

window.addEventListener('popstate', (event) => {
  if (event.state) loadPage(event.state.pageName, event.state.data, false);
});

/**
 * Load an HTML view into the app container, set up view-specific listeners.
 * Each view has its own initialization logic called after DOM injection.
 */
function loadPage(pageName, data = {}, addToHistory = true) {
  fetch(`views/${pageName}`)
    .then(res => res.text())
    .then(html => {
      document.getElementById('app').innerHTML = html;
      if (addToHistory) history.pushState({ pageName, data }, "", `#${pageName}`);

      // View-specific setup
      if (pageName === 'formView.html') setupFormListeners();
      else if (pageName === 'landingView.html') setupLandingPage();
      else if (pageName === 'downloadView.html') startDownload(data.file);
      else if (pageName === 'searchResults.html') renderSearchResults(data);
    });
}

// --- Form Prefill from License File ---

/**
 * Maps .properties key-value pairs to form inputs.
 * Handles:
 * - dot.notation → camelCase conversion
 * - Dynamic module grid generation for unknown fields
 * - Dynamic feature toggle generation
 * - Checkbox state restoration from "1"/"0" values
 */
function prefillFormFromData(data) {
  for (const [key, value] of Object.entries(data)) {
    // Normalize: local.* → locale.* (backward compat)
    let normalizedKey = key.replace(/^local\./g, 'locale.');

    // Convert to camelCase for form field lookup
    let inputName = normalizedKey
      .replace(/\.(.)/g, (_, c) => c.toUpperCase())
      .replace(/_([a-z])/g, (_, c) => c.toUpperCase());

    let input = document.querySelector(`[name="${inputName}"]`);

    // Generate form fields dynamically for unknown keys
    if (!input && key.startsWith("module")) {
      appendModuleGrid(key);
      input = document.querySelector(`[name="${inputName}"]`);
    }

    if (input?.type === "checkbox") {
      input.checked = value === "1" || value === "true";
    } else if (input) {
      input.value = value;
    }
  }
}

// --- File Upload with Security Validation ---

function setupFileUpload() {
  document.getElementById('fileInput').addEventListener('change', function () {
    const forbiddenMime = [
      "application/x-msdownload", "application/javascript",
      "application/x-sh", "application/x-python-code",
      "application/x-executable"
    ];

    const file = this.files[0];
    if (file && forbiddenMime.includes(file.type)) {
      alert('This file type is not allowed.');
      this.value = "";
    }
  });
}

// --- Secure Form Submission with CSRF ---

async function submitForm(form) {
  const formData = new FormData(form);

  // Normalize checkboxes: unchecked = "0", checked = "1"
  form.querySelectorAll('input[type="checkbox"]').forEach(cb => {
    formData.delete(cb.name);
    formData.append(cb.name, cb.checked ? "1" : "0");
  });

  const csrf = await fetch("/api/csrf-token").then(r => r.json());

  const res = await fetch("/api/submit-form", {
    method: "POST",
    headers: { [csrf.headerName]: csrf.token },
    body: formData
  });

  if (res.ok) {
    const { file } = await res.json();
    loadPage("downloadView.html", { file });
  }
}

// --- Search/Filter/Sort ---

let allResults = [];
let filterActiveOnly = false;
let sortNewestFirst = true;
let searchQuery = "";

function renderFilteredResults() {
  let filtered = [...allResults];

  if (filterActiveOnly) filtered = filtered.filter(r => r.active);
  if (searchQuery) {
    filtered = filtered.filter(r =>
      r.customerAlias?.toLowerCase().includes(searchQuery) ||
      r.id?.toLowerCase().includes(searchQuery));
  }

  filtered.sort((a, b) => {
    const da = new Date(a.creationDate), db = new Date(b.creationDate);
    return sortNewestFirst ? db - da : da - db;
  });

  renderCards(filtered);
}
