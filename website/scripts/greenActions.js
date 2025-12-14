/*

Renders Green Actions from data.json
Source: residents[].greenActions[]

*/

(() => {
	const store = window.communityDataStore;
	if (!store) return;

	const { loadCommunityData, safeText } = store;

	const heroMembersEl = document.getElementById("heroMembersValue");
	const heroActionsEl = document.getElementById("heroActionsValue");
	const listEl = document.getElementById("greenActionsList");
	const countEl = document.getElementById("greenActionsCount");
	const emptyEl = document.getElementById("greenActionsEmpty");

	function toInt(value, fallback = 0) {
		const n = Number.parseInt(String(value ?? ""), 10);
		return Number.isFinite(n) ? n : fallback;
	}

	function createActionCard(action) {
		const name = safeText(action?.name);
		const description = safeText(action?.description);
		const points = toInt(action?.points, 0);
		const day = safeText(action?.day);

		const card = document.createElement("article");
		card.className = "green-action-card";
		card.innerHTML = `
			<div class="green-action-card-top">
				<h3 class="green-action-name">${name}</h3>
				<div class="green-action-points"><strong>${points}</strong><span>points</span></div>
			</div>
			<p class="green-action-desc">${description}</p>
			<div class="green-action-meta">
				<span class="green-action-date">${day}</span>
			</div>
		`;
		return card;
	}

	function flattenGreenActions(data) {
		const residents = Array.isArray(data?.residents) ? data.residents : [];
		const actions = [];
		for (const resident of residents) {
			const a = Array.isArray(resident?.greenActions) ? resident.greenActions : [];
			for (const entry of a) {
				if (!entry) continue;
				// Ensure required fields exist; omit anything empty
				const name = String(entry?.name ?? "").trim();
				const day = String(entry?.day ?? "").trim();
				if (!name || !day) continue;
				actions.push({
					name,
					description: entry?.description ?? "",
					points: entry?.points ?? 0,
					day,
				});
			}
		}
		return actions;
	}

	function render(data) {
		if (heroMembersEl) {
			const membersCount = Number.isFinite(Number(data?.count))
				? Number(data.count)
				: Array.isArray(data?.residents)
					? data.residents.length
					: 0;
			heroMembersEl.textContent = String(membersCount);
		}

		const actions = flattenGreenActions(data);
		if (heroActionsEl) heroActionsEl.textContent = String(actions.length);
		if (countEl) countEl.textContent = String(actions.length);

		if (!listEl) return;
		listEl.innerHTML = "";

		if (actions.length === 0) {
			if (emptyEl) emptyEl.hidden = false;
			return;
		}
		if (emptyEl) emptyEl.hidden = true;

		for (const action of actions) {
			listEl.appendChild(createActionCard(action));
		}
	}

	const init = async () => {
		const { data, source, error } = await loadCommunityData();
		if (!data && source === "none") {
			console.error("CloverNet: Failed to load data.json for Green Actions", error);
		}
		render(data);
	};

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
