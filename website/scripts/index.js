/*

	This file powers the moving namecards strip on the home page

	How it works:
	- The original namecards are duplicated once
	- The track is translated left continuously with requestAnimationFrame
	- When the scroll offset reaches one full set of originals it wraps back to 0 creating an endless loop
*/

(() => {
	const viewport = document.querySelector(".namecards-inner");
	const track = viewport?.querySelector(".namecards-track");
	if (!viewport || !track) return;

	const prefersReducedMotion = window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches;
	if (prefersReducedMotion) return;

	track.querySelectorAll(".namecard-card[data-clone='true']").forEach((n) => n.remove());
	const originals = Array.from(track.querySelectorAll(".namecard-card[data-original='true']"));
	if (originals.length < 2) return;

	originals
		.map((el) => {
			const clone = el.cloneNode(true);
			clone.dataset.clone = "true";
			clone.removeAttribute("data-original");
			return clone;
		})
		.forEach((clone) => track.appendChild(clone));

	const speedPxPerSecond = 100;
	let offsetPx = 0;
	let cyclePx = 0;
	let lastTs = 0;
	let rafId = 0;

	function getGapPx() {
		const cs = getComputedStyle(track);
		const gap = cs.gap || cs.columnGap || "0";
		const parsed = parseFloat(gap);
		return Number.isFinite(parsed) ? parsed : 0;
	}

	function computeCyclePx() {
		const first = track.querySelector(".namecard-card");
		if (!first) return;
		const cardWidth = first.getBoundingClientRect().width;
		cyclePx = (cardWidth + getGapPx()) * originals.length;
	}

	function render() {
		track.style.transform = `translate3d(${-offsetPx}px, 0, 0)`;
	}

	function tick(ts) {
		if (!lastTs) lastTs = ts;
		const dt = Math.min(0.05, (ts - lastTs) / 1000);
		lastTs = ts;

		offsetPx += speedPxPerSecond * dt;
		if (cyclePx > 0 && offsetPx >= cyclePx) offsetPx -= cyclePx;
		render();
		rafId = window.requestAnimationFrame(tick);
	}

	function onResize() {
		computeCyclePx();
		if (cyclePx > 0) offsetPx = offsetPx % cyclePx;
		render();
	}

	computeCyclePx();
	render();
	rafId = window.requestAnimationFrame(tick);
	window.addEventListener("resize", onResize);

	window.addEventListener("beforeunload", () => {
		if (rafId) window.cancelAnimationFrame(rafId);
	});
})();
