/**
 * app.js
 * ──────
 * UI logic for TheMealDB Explorer.
 * Handles: search, category browser, random meal, recipe detail (ingredients + YouTube embed).
 * Never calls fetch() directly — all API calls go through api.js.
 */

import {
  searchMeals,
  getMealById,
  getRandomMeal,
  getMealsByCategory,
  getCategories,
} from "./api.js";

// ── DOM references ────────────────────────────────────────────────

const searchInput    = document.getElementById("search-input");
const searchBtn      = document.getElementById("search-btn");
const randomBtn      = document.getElementById("random-btn");
const resultsGrid    = document.getElementById("results-grid");
const resultsSection = document.getElementById("results-section");
const resultsTitle   = document.getElementById("results-title");
const categoriesGrid = document.getElementById("categories-grid");
const detailModal    = document.getElementById("detail-modal");
const detailContent  = document.getElementById("detail-content");
const modalClose     = document.getElementById("modal-close");
const toast          = document.getElementById("toast");
const loader         = document.getElementById("loader");

// ── Initialise ────────────────────────────────────────────────────

document.addEventListener("DOMContentLoaded", () => {
  loadCategories();
  bindEvents();
});

function bindEvents() {
  // Search on button click
  searchBtn.addEventListener("click", handleSearch);

  // Search on Enter key
  searchInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") handleSearch();
  });

  // Random meal
  randomBtn.addEventListener("click", handleRandom);

  // Close modal on × button
  modalClose.addEventListener("click", closeModal);

  // Close modal on backdrop click
  detailModal.addEventListener("click", (e) => {
    if (e.target === detailModal) closeModal();
  });

  // Close modal on Escape key
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") closeModal();
  });
}

// ── Search ────────────────────────────────────────────────────────

async function handleSearch() {
  const query = searchInput.value.trim();
  if (!query) {
    showToast("Please enter a meal name to search.");
    return;
  }

  showLoader(true);
  try {
    const meals = await searchMeals(query);
    if (!meals || meals.length === 0) {
      showToast(`No meals found for "${query}".`);
      showResults([], `Results for "${query}"`);
    } else {
      showResults(meals, `Results for "${query}" (${meals.length} found)`);
    }
  } catch (err) {
    showToast("Search failed. Is the backend running on port 8080?");
    console.error(err);
  } finally {
    showLoader(false);
  }
}

// ── Random Meal ───────────────────────────────────────────────────

async function handleRandom() {
  showLoader(true);
  randomBtn.disabled = true;
  try {
    const meal = await getRandomMeal();
    openMealDetail(meal);
  } catch (err) {
    showToast("Could not fetch a random meal. Try again!");
    console.error(err);
  } finally {
    showLoader(false);
    randomBtn.disabled = false;
  }
}

// ── Categories ────────────────────────────────────────────────────

async function loadCategories() {
  try {
    const categories = await getCategories();
    renderCategories(categories);
  } catch (err) {
    categoriesGrid.innerHTML =
      `<p class="error-msg">Could not load categories. Make sure the backend is running.</p>`;
    console.error(err);
  }
}

function renderCategories(categories) {
  if (!categories || categories.length === 0) {
    categoriesGrid.innerHTML = "<p>No categories available.</p>";
    return;
  }

  categoriesGrid.innerHTML = categories
    .map(
      (cat) => `
      <button class="category-card" data-category="${escHtml(cat.name)}" 
              aria-label="Browse ${escHtml(cat.name)} meals">
        <img src="${escHtml(cat.thumbnail)}" 
             alt="${escHtml(cat.name)}" 
             loading="lazy"
             onerror="this.src='placeholder.png'"/>
        <span class="category-name">${escHtml(cat.name)}</span>
      </button>`
    )
    .join("");

  // Attach click handlers to all category cards
  categoriesGrid.querySelectorAll(".category-card").forEach((card) => {
    card.addEventListener("click", () => handleCategoryClick(card.dataset.category));
  });
}

async function handleCategoryClick(categoryName) {
  showLoader(true);
  try {
    const meals = await getMealsByCategory(categoryName);
    showResults(
      meals,
      `${categoryName} meals (${meals ? meals.length : 0} found)`
    );
    // Scroll to results
    resultsSection.scrollIntoView({ behavior: "smooth" });
  } catch (err) {
    showToast(`Could not load meals for category "${categoryName}".`);
    console.error(err);
  } finally {
    showLoader(false);
  }
}

// ── Results Grid ─────────────────────────────────────────────────

function showResults(meals, title) {
  resultsTitle.textContent = title;
  resultsSection.style.display = "block";

  if (!meals || meals.length === 0) {
    resultsGrid.innerHTML = `<p class="empty-msg">No meals to display.</p>`;
    return;
  }

  resultsGrid.innerHTML = meals
    .map(
      (meal) => `
      <button class="meal-card" data-id="${escHtml(meal.id)}" 
              aria-label="View details for ${escHtml(meal.name)}">
        <img src="${escHtml(meal.thumbnail || "")}" 
             alt="${escHtml(meal.name)}"
             loading="lazy"
             onerror="this.src='placeholder.png'"/>
        <div class="meal-card-body">
          <h3 class="meal-card-name">${escHtml(meal.name)}</h3>
          ${meal.category ? `<span class="meal-card-tag">${escHtml(meal.category)}</span>` : ""}
          ${meal.area    ? `<span class="meal-card-tag secondary">${escHtml(meal.area)}</span>` : ""}
        </div>
      </button>`
    )
    .join("");

  // Attach click handlers
  resultsGrid.querySelectorAll(".meal-card").forEach((card) => {
    card.addEventListener("click", () => loadAndOpenMealDetail(card.dataset.id));
  });
}

// ── Recipe Detail Modal ───────────────────────────────────────────

async function loadAndOpenMealDetail(id) {
  showLoader(true);
  try {
    const meal = await getMealById(id);
    openMealDetail(meal);
  } catch (err) {
    showToast("Could not load meal details. Please try again.");
    console.error(err);
  } finally {
    showLoader(false);
  }
}

function openMealDetail(meal) {
  detailContent.innerHTML = buildDetailHTML(meal);
  detailModal.classList.add("open");
  detailModal.setAttribute("aria-hidden", "false");
  document.body.style.overflow = "hidden";
  // Focus the modal for accessibility
  detailModal.querySelector(".modal-inner").focus();
}

function closeModal() {
  detailModal.classList.remove("open");
  detailModal.setAttribute("aria-hidden", "true");
  document.body.style.overflow = "";
}

function buildDetailHTML(meal) {
  // Build ingredients list
  const ingredientsHTML =
    meal.ingredients && meal.ingredients.length > 0
      ? `<ul class="ingredients-list">
          ${meal.ingredients
            .map(
              (ing) =>
                `<li>
                  <span class="ing-name">${escHtml(ing.name)}</span>
                  ${ing.measure ? `<span class="ing-measure">${escHtml(ing.measure)}</span>` : ""}
                </li>`
            )
            .join("")}
        </ul>`
      : "<p>No ingredients listed.</p>";

  // Build instructions
  const instructionsHTML = meal.instructions
    ? meal.instructions
        .split(/\r?\n/)
        .filter((line) => line.trim())
        .map((line) => `<p>${escHtml(line)}</p>`)
        .join("")
    : "<p>No instructions available.</p>";

  // Build YouTube embed
  const youtubeHTML = meal.youtubeUrl
    ? (() => {
        const videoId = extractYouTubeId(meal.youtubeUrl);
        return videoId
          ? `<div class="video-section">
               <h3>Watch Recipe Video</h3>
               <div class="video-wrapper">
                 <iframe
                   src="https://www.youtube.com/embed/${videoId}"
                   title="Recipe video for ${escHtml(meal.name)}"
                   frameborder="0"
                   allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                   allowfullscreen
                   loading="lazy">
                 </iframe>
               </div>
             </div>`
          : "";
      })()
    : "";

  // Build tags
  const tagsHTML = meal.tags
    ? meal.tags
        .split(",")
        .map((t) => `<span class="tag">${escHtml(t.trim())}</span>`)
        .join("")
    : "";

  // Source link
  const sourceHTML = meal.sourceUrl
    ? `<a href="${escHtml(meal.sourceUrl)}" target="_blank" rel="noopener noreferrer" class="source-link">
         View Original Recipe ↗
       </a>`
    : "";

  return `
    <div class="detail-hero">
      <img src="${escHtml(meal.thumbnail || "")}" 
           alt="${escHtml(meal.name)}"
           onerror="this.src='placeholder.png'"/>
      <div class="detail-hero-text">
        <h2>${escHtml(meal.name)}</h2>
        <div class="detail-meta">
          ${meal.category ? `<span class="detail-badge">${escHtml(meal.category)}</span>` : ""}
          ${meal.area     ? `<span class="detail-badge secondary">${escHtml(meal.area)}</span>` : ""}
        </div>
        ${tagsHTML ? `<div class="tags-row">${tagsHTML}</div>` : ""}
        ${sourceHTML}
      </div>
    </div>

    <div class="detail-body">
      <section class="ingredients-section">
        <h3>Ingredients</h3>
        ${ingredientsHTML}
      </section>

      <section class="instructions-section">
        <h3>Instructions</h3>
        <div class="instructions-text">
          ${instructionsHTML}
        </div>
      </section>
    </div>

    ${youtubeHTML}
  `;
}

// ── Helpers ───────────────────────────────────────────────────────

/** Extract YouTube video ID from a watch URL or embed URL. */
function extractYouTubeId(url) {
  if (!url) return null;
  const match = url.match(
    /(?:youtube\.com\/watch\?v=|youtu\.be\/|youtube\.com\/embed\/)([a-zA-Z0-9_-]{11})/
  );
  return match ? match[1] : null;
}

/** Show/hide the full-page loading overlay. */
function showLoader(visible) {
  loader.style.display = visible ? "flex" : "none";
}

/** Show a temporary toast notification. */
function showToast(message) {
  toast.textContent = message;
  toast.classList.add("show");
  setTimeout(() => toast.classList.remove("show"), 3500);
}

/** Escape HTML special chars to prevent XSS. */
function escHtml(str) {
  if (!str) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}