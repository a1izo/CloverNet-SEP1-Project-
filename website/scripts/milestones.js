/*

  Milestones page renderer
  - Loads data from data.json via
  - Renders milestone progress circles + labels
  - Renders unlocked/upcoming rewards from the same milestones list

*/

(() => {
	const SVG_NS = "http://www.w3.org/2000/svg";

	function formatNumber(value) {
		const n = Number(value);
		if (!Number.isFinite(n)) return "0";
		return n.toLocaleString("en-US");
	}

	function formatPoints(value) {
		return `${formatNumber(value)} pts`;
	}

	function createSvgCheck() {
		const svg = document.createElementNS(SVG_NS, "svg");
		svg.setAttribute("viewBox", "0 0 24 24");
		svg.setAttribute("width", "18");
		svg.setAttribute("height", "18");
		svg.setAttribute("fill", "none");
		svg.setAttribute("aria-hidden", "true");

		const path = document.createElementNS(SVG_NS, "path");
		path.setAttribute("d", "M20 6L9 17l-5-5");
		path.setAttribute("stroke", "currentColor");
		path.setAttribute("stroke-width", "2.5");
		path.setAttribute("stroke-linecap", "round");
		path.setAttribute("stroke-linejoin", "round");
		svg.appendChild(path);

		return svg;
	}

	function createSvgX() {
		const svg = document.createElementNS(SVG_NS, "svg");
		svg.setAttribute("class", "milestones-x");
		svg.setAttribute("viewBox", "0 0 24 24");
		svg.setAttribute("width", "22");
		svg.setAttribute("height", "22");
		svg.setAttribute("fill", "none");
		svg.setAttribute("aria-hidden", "true");

		const p1 = document.createElementNS(SVG_NS, "path");
		p1.setAttribute("d", "M7 7l10 10");
		p1.setAttribute("stroke", "currentColor");
		p1.setAttribute("stroke-width", "2.8");
		p1.setAttribute("stroke-linecap", "round");

		const p2 = document.createElementNS(SVG_NS, "path");
		p2.setAttribute("d", "M17 7L7 17");
		p2.setAttribute("stroke", "currentColor");
		p2.setAttribute("stroke-width", "2.8");
		p2.setAttribute("stroke-linecap", "round");

		svg.appendChild(p1);
		svg.appendChild(p2);
		return svg;
	}

	function getMilestonesFromData(data) {
		const raw = data?.milestones;
		if (!Array.isArray(raw)) return [];

		return raw
			.map((m) => ({
				name: String(m?.name ?? "").trim(),
				description: String(m?.description ?? "").trim(),
				points: Number(m?.points),
			}))
			.filter((m) => m.name && Number.isFinite(m.points))
			.sort((a, b) => a.points - b.points);
	}

	function clearElement(el) {
		while (el?.firstChild) el.removeChild(el.firstChild);
	}

	function renderProgress({ milestones, communityPoints, stepsEl, labelsEl }) {
		clearElement(stepsEl);
		clearElement(labelsEl);

		if (!milestones.length) return;

		stepsEl.style.setProperty("--milestones-count", String(milestones.length));
		labelsEl.style.setProperty("--milestones-count", String(milestones.length));

		let firstUpcomingIndex = milestones.findIndex((m) => communityPoints < m.points);
		if (firstUpcomingIndex === -1) firstUpcomingIndex = milestones.length;

		const doneCount = firstUpcomingIndex;
		const lastDoneIndex = Math.max(-1, doneCount - 1);
		const railProgress = milestones.length <= 1
			? 0
			: Math.max(0, Math.min(1, lastDoneIndex / (milestones.length - 1)));

		stepsEl.style.setProperty("--rail-progress", String(railProgress));

		milestones.forEach((m, index) => {
			const isDone = communityPoints >= m.points;
			const isActive = !isDone && index === firstUpcomingIndex;

			const wrap = document.createElement("div");
			wrap.className = "milestones-stepwrap";
			wrap.setAttribute("role", "listitem");
			wrap.setAttribute(
				"aria-label",
				`${m.name} milestone ${isDone ? "unlocked" : isActive ? "in progress" : "locked"}`
			);

			const step = document.createElement("div");
			step.className = "milestones-step";
			if (isDone) step.classList.add("milestones-step--done");
			else if (isActive) step.classList.add("milestones-step--active");
			else step.classList.add("milestones-step--locked");

			const icon = document.createElement("span");
			icon.className = "milestones-step-icon";
			icon.setAttribute("aria-hidden", "true");
			icon.appendChild(isDone ? createSvgCheck() : createSvgX());
			step.appendChild(icon);

			const mobileLabel = document.createElement("div");
			mobileLabel.className = "milestones-mobile-label milestones-label";
			if (isDone) mobileLabel.classList.add("milestones-label--done");
			else if (isActive) mobileLabel.classList.add("milestones-label--active");
			mobileLabel.setAttribute("aria-hidden", "true");

			const mobileName = document.createElement("div");
			mobileName.className = "milestones-label-name";
			mobileName.textContent = m.name;
			const mobilePts = document.createElement("div");
			mobilePts.className = "milestones-label-points";
			mobilePts.textContent = formatPoints(m.points);

			mobileLabel.appendChild(mobileName);
			mobileLabel.appendChild(mobilePts);

			wrap.appendChild(step);
			wrap.appendChild(mobileLabel);
			stepsEl.appendChild(wrap);

			const label = document.createElement("div");
			label.className = "milestones-label";
			if (isDone) label.classList.add("milestones-label--done");
			else if (isActive) label.classList.add("milestones-label--active");

			const name = document.createElement("div");
			name.className = "milestones-label-name";
			name.textContent = m.name;
			const pts = document.createElement("div");
			pts.className = "milestones-label-points";
			pts.textContent = formatPoints(m.points);

			label.appendChild(name);
			label.appendChild(pts);
			labelsEl.appendChild(label);
		});
	}

	function createRewardCard({ milestone, isDone, isNext, communityPoints }) {
		const article = document.createElement("article");
		article.className = "reward-card milestone-box";
		article.setAttribute(
			"aria-label",
			`${milestone.name} reward ${isDone ? "unlocked" : "upcoming"}`
		);

		const icon = document.createElement("div");
		icon.className = isDone ? "reward-icon reward-icon--done" : "reward-icon";
		icon.setAttribute("aria-hidden", "true");
		icon.appendChild(isDone ? createSvgCheck() : createSvgX());

		const body = document.createElement("div");
		body.className = "reward-body";

		const titleRow = document.createElement("div");
		titleRow.className = "reward-title-row";

		const h3 = document.createElement("h3");
		h3.textContent = milestone.name;
		titleRow.appendChild(h3);

		if (!isDone && isNext) {
			const pill = document.createElement("span");
			pill.className = "reward-pill";
			pill.setAttribute("aria-label", "Next reward");
			pill.textContent = "NEXT";
			titleRow.appendChild(pill);
		}

		const p = document.createElement("p");
		p.textContent = milestone.description || "";

		const meta = document.createElement("div");
		meta.className = "reward-meta";

		const left = document.createElement("span");
		left.className = "reward-meta-left";

		if (isDone) {
			left.textContent = `Unlocked at ${formatNumber(milestone.points)} points`;
			meta.appendChild(left);
		} else {
			left.textContent = `${formatNumber(milestone.points)} points required`;
			const right = document.createElement("span");
			right.className = "reward-meta-right";
			const toGo = Math.max(0, Math.round(milestone.points - communityPoints));
			right.textContent = `${formatNumber(toGo)} to go`;
			meta.appendChild(left);
			meta.appendChild(right);
		}

		body.appendChild(titleRow);
		body.appendChild(p);
		body.appendChild(meta);

		article.appendChild(icon);
		article.appendChild(body);
		return article;
	}

	function renderRewards({ milestones, communityPoints, unlockedEl, upcomingEl }) {
		clearElement(unlockedEl);
		clearElement(upcomingEl);

		if (!milestones.length) return;

		const unlocked = milestones.filter((m) => communityPoints >= m.points);
		const upcoming = milestones.filter((m) => communityPoints < m.points);

		const next = upcoming.length ? upcoming[0] : null;

		unlocked.forEach((m) => {
			unlockedEl.appendChild(
				createRewardCard({ milestone: m, isDone: true, isNext: false, communityPoints })
			);
		});

		upcoming.forEach((m) => {
			upcomingEl.appendChild(
				createRewardCard({ milestone: m, isDone: false, isNext: next?.name === m.name && next?.points === m.points, communityPoints })
			);
		});
	}

	async function init() {
		const stepsEl = document.getElementById("milestonesSteps");
		const labelsEl = document.getElementById("milestonesLabels");
		const scoreEl = document.getElementById("communityGreenPoints");
		const unlockedEl = document.getElementById("unlockedRewards");
		const upcomingEl = document.getElementById("upcomingRewards");

		if (!stepsEl || !labelsEl || !scoreEl || !unlockedEl || !upcomingEl) return;

		if (!window.communityDataStore?.loadCommunityData) {
			return;
		}

		const { data } = await window.communityDataStore.loadCommunityData({ url: "data.json" });
		const communityPoints = Number(data?.communityPoints) || 0;
		scoreEl.textContent = formatNumber(communityPoints);

		const milestones = getMilestonesFromData(data);

		renderProgress({ milestones, communityPoints, stepsEl, labelsEl });
		renderRewards({ milestones, communityPoints, unlockedEl, upcomingEl });
	}

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
