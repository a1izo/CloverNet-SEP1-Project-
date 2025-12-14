/*

	How it works:
	- Load the community data 
	- Render offers and requests into the two .trades-cards columns
	- Update the stats counters
	- Filter cards by type 
*/

(() => {
	const store = window.communityDataStore;
	if (!store) return;

	const { loadCommunityData, normalize, titleCase, safeText } = store;

	function $ (selector) {
		return document.querySelector(selector);
	}

	function $all(selector) {
		return Array.from(document.querySelectorAll(selector));
	}

	function setActiveFilterButton(buttons, activeButton) {
		buttons.forEach((b) => {
			b.classList.toggle("active", b === activeButton);
			b.setAttribute("aria-pressed", b === activeButton ? "true" : "false");
		});
	}

	function setStats(offersCount, requestsCount) {
		const boxes = $all(".stats-bar .stats-box");
		const offersStrong = boxes[0]?.querySelector("strong");
		const requestsStrong = boxes[1]?.querySelector("strong");
		if (offersStrong) offersStrong.textContent = String(offersCount);
		if (requestsStrong) requestsStrong.textContent = String(requestsCount);
	}

	function normalizeKind(type) {
		return normalize(type) === "goods" ? "goods" : "service";
	}

	function normalizeUrgency(urgency) {
		const u = normalize(urgency);
		return u === "high" || u === "medium" || u === "low" ? u : "medium";
	}

	function makeOfferCard(offer) {
		const kind = normalizeKind(offer?.type);
		const points = Number(offer?.points);
		const stock = Number(offer?.stock);

		const card = document.createElement("div");
		card.className = "trade-card offer-card";
		card.dataset.kind = kind;
		card.innerHTML = `
			<div class="trade-card-header">
				<span class="trade-tag ${kind}">${titleCase(kind)}</span>
				<span class="trade-points">${Number.isFinite(points) ? points : 0}<br><span class="trade-points-label">points</span></span>
			</div>
			<div class="trade-card-body">
				<h3>${safeText(offer?.name)}</h3>
				<div class="trade-meta">Offered by ${safeText(offer?.by)}</div>
				<div class="trade-desc">${safeText(offer?.description)}</div>
			</div>
			<div class="trade-card-footer">
				<span class="trade-availability"><span class="dot available"></span>${Number.isFinite(stock) ? stock : 0} available</span>
			</div>
		`;
		return card;
	}

	function makeRequestCard(request) {
		const kind = normalizeKind(request?.type);
		const points = Number(request?.points);
		const urgency = normalizeUrgency(request?.urgency);

		const card = document.createElement("div");
		card.className = "trade-card request-card";
		card.dataset.kind = kind;
		card.innerHTML = `
			<div class="trade-card-header">
				<span class="trade-tag ${kind}">${titleCase(kind)}</span>
				<span class="trade-points offering">${Number.isFinite(points) ? points : 0}<br><span class="trade-points-label">points</span></span>
			</div>
			<div class="trade-card-body">
				<h3>${safeText(request?.name)}</h3>
				<div class="trade-meta">Requested by ${safeText(request?.by)}</div>
				<div class="trade-desc">${safeText(request?.description)}</div>
			</div>
			<div class="trade-card-footer">
				<span class="trade-priority ${urgency}"><span class="dot ${urgency}"></span>${titleCase(urgency)} Priority</span>
			</div>
		`;
		return card;
	}


	function applyFilter(filterText) {
		const f = normalize(filterText);
		const want = f === "services" ? "service" : f;
		$all(".trade-card").forEach((card) => {
			const kind = normalize(card.dataset.kind);
			card.style.display = want === "all" || kind === want ? "" : "none";
		});
	}

	async function init() {
		const offersEl = $(".trades-column.offers .trades-cards");
		const requestsEl = $(".trades-column.requests .trades-cards");
		const buttons = $all(".marketplace-filters button");
		if (!offersEl || !requestsEl || buttons.length === 0) return;

		const { data, source, error } = await loadCommunityData();
		if (!data && source === "none") {
			console.error("CloverNet: Failed to load data.json for Trades", error);
			showLoadError(offersEl, requestsEl);
			return;
		}

		const offers = Array.isArray(data.offers) ? data.offers : [];
		const requests = Array.isArray(data.requests) ? data.requests : [];

		offersEl.innerHTML = "";
		requestsEl.innerHTML = "";
		offers.forEach((o) => offersEl.appendChild(makeOfferCard(o)));
		requests.forEach((r) => requestsEl.appendChild(makeRequestCard(r)));
		setStats(offers.length, requests.length);

		buttons.forEach((button) => {
			button.addEventListener("click", () => {
				setActiveFilterButton(buttons, button);
				applyFilter(button.textContent);
			});
		});

		const active = buttons.find((b) => b.classList.contains("active")) || buttons[0];
		setActiveFilterButton(buttons, active);
		applyFilter(active.textContent);
	}

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
