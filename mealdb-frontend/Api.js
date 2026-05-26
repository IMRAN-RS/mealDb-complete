/**
 * api.js
 * ──────
 * All communication with our Spring Boot backend lives here.
 * The UI (app.js) never calls fetch() directly — it always goes through this module.
 * If the backend URL changes, only BASE_URL below needs updating.
 */

const BASE_URL = "http://localhost:8080/api/v1";

/**
 * Generic fetch wrapper.
 * Returns the parsed `data` field from the ApiResponse envelope,
 * or throws an Error with the `message` field on failure.
 */
async function apiFetch(path) {
  const res = await fetch(`${BASE_URL}${path}`);
  const json = await res.json();
  if (!json.success) {
    throw new Error(json.message || "Unknown API error");
  }
  return json.data;
}

// ── Meals ────────────────────────────────────────────────────────

/** Search meals by name (partial match). */
export async function searchMeals(query) {
  return apiFetch(`/meals/search?q=${encodeURIComponent(query)}`);
}

/** Get full meal detail by ID. */
export async function getMealById(id) {
  return apiFetch(`/meals/${id}`);
}

/** Get a random meal (always fresh). */
export async function getRandomMeal() {
  return apiFetch("/meals/random");
}

/** Filter meals by category name. Returns summary list (id, name, thumbnail). */
export async function getMealsByCategory(category) {
  return apiFetch(`/meals?category=${encodeURIComponent(category)}`);
}

/** Filter meals by cuisine area. Returns summary list. */
export async function getMealsByArea(area) {
  return apiFetch(`/meals?area=${encodeURIComponent(area)}`);
}

/** Filter meals by ingredient. Returns summary list. */
export async function getMealsByIngredient(ingredient) {
  return apiFetch(`/meals?ingredient=${encodeURIComponent(ingredient)}`);
}

// ── Metadata ─────────────────────────────────────────────────────

/** Get all meal categories (with thumbnails and descriptions). */
export async function getCategories() {
  return apiFetch("/categories");
}

/** Get all cuisine areas. */
export async function getAreas() {
  return apiFetch("/areas");
}

/** Get all ingredients. */
export async function getIngredients() {
  return apiFetch("/ingredients");
}