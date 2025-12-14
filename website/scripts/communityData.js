/*

	loader for clovernet pages that read data from data.json

  How it works:
  - Tries to fetch data.json over HTTP
  - Caches the last good payload in localStorage so refreshes are fast
  - Exposes the latest object on window.communityData

*/

(() => {
	const DEFAULT_STORAGE_KEY = "communityData";

	function normalize(text) {
		return String(text ?? "").trim().toLowerCase();
	}

	function titleCase(text) {
		const s = String(text ?? "").trim();
		if (!s) return "";
		return s.charAt(0).toUpperCase() + s.slice(1);
	}

	function safeText(text) {
		return String(text ?? "");
	}

	async function loadCommunityData({
		url = "data.json",
		storageKey = DEFAULT_STORAGE_KEY,
		cache = "no-store",
	} = {}) {
		const resolvedUrl = new URL(url, window.location.href).toString();

		try {
			const response = await fetch(resolvedUrl, { cache });
			if (!response.ok) throw new Error(`HTTP ${response.status}`);
			const data = await response.json();

			window.communityData = data;
			try {
				localStorage.setItem(storageKey, JSON.stringify(data));
			} catch {
			}

			return { data, source: "network" };
		} catch (error) {
			try {
				const cached = localStorage.getItem(storageKey);
				if (cached) {
					const data = JSON.parse(cached);
					window.communityData = data;
					return { data, source: "cache" };
				}
			} catch {
			}

			return { data: null, source: "none", error };
		}
	}

	window.communityDataStore = {
		loadCommunityData,
		normalize,
		titleCase,
		safeText,
	};
})();
