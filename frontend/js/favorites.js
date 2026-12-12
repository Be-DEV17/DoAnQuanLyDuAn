// Client-side Favorites store (Option C: stored in localStorage, zero backend dependency)
const FAV_KEY = 'zenflow_favorites_v1';

export function getFavorites() {
  try {
    const raw = localStorage.getItem(FAV_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function isFavorite(type, id) {
  return getFavorites().some((item) => item.type === type && String(item.id) === String(id));
}

export function toggleFavorite(item) {
  const list = getFavorites();
  const idx = list.findIndex((f) => f.type === item.type && String(f.id) === String(item.id));
  let added = false;
  if (idx >= 0) {
    list.splice(idx, 1);
  } else {
    list.unshift({
      type: item.type, // 'CLASS' | 'COURSE'
      id: item.id,
      title: item.title,
      subtitle: item.subtitle || '',
      priceDisplay: item.priceDisplay || '',
      image: item.image || '',
      href: item.href || (item.type === 'COURSE' ? `courses.html?id=${item.id}` : `classes.html?id=${item.id}`)
    });
    added = true;
  }
  localStorage.setItem(FAV_KEY, JSON.stringify(list));
  window.dispatchEvent(new CustomEvent('zenflow:favorites-changed', { detail: { count: list.length } }));
  return { added, count: list.length };
}

export function removeFavorite(type, id) {
  const list = getFavorites().filter((f) => !(f.type === type && String(f.id) === String(id)));
  localStorage.setItem(FAV_KEY, JSON.stringify(list));
  window.dispatchEvent(new CustomEvent('zenflow:favorites-changed', { detail: { count: list.length } }));
  return list;
}
