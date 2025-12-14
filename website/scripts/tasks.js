/*

	How it works:
	- Load the community data 
	-  Render communalTasks into the .task-grid as .task-card elements
	- Update the hero counters and category counts.
	- Apply filtering 
*/

(() => {
	const store = window.communityDataStore;
	if (!store) return;

	const { loadCommunityData, normalize, titleCase, safeText } = store;

	const categoryBoxes = Array.from(document.querySelectorAll(".categories .cat-box"));
	const taskGrid = document.querySelector(".tasks-section .task-grid");
	const heroAvailableStrong = document.querySelectorAll(".stats-row .stat-box strong")[0] || null;
	const heroMembersStrong = document.querySelectorAll(".stats-row .stat-box strong")[1] || null;
	const totalPointsEl = document.querySelector(".circle");

	if (categoryBoxes.length === 0) return;

	let taskCards = [];

	function setHeroStats(availableCount, membersCount) {
		if (heroAvailableStrong) heroAvailableStrong.textContent = String(availableCount);
		if (heroMembersStrong) heroMembersStrong.textContent = String(membersCount);
	}

	function setActiveCategory(activeBox) {
		categoryBoxes.forEach((box) => {
			box.classList.remove("active");
			box.setAttribute("aria-pressed", "false");
		});
		activeBox.classList.add("active");
		activeBox.setAttribute("aria-pressed", "true");
	}

	function updateCategoryCounts() {
		const counts = taskCards.reduce((acc, card) => {
			const t = normalize(card.getAttribute("data-type") || "all");
			acc[t] = (acc[t] || 0) + 1;
			acc.all = (acc.all || 0) + 1;
			return acc;
		}, {});

		categoryBoxes.forEach((box) => {
			const boxType = normalize(box.getAttribute("data-type") || "all");
			const p = box.querySelector("p");
			if (!p) return;
			if (boxType === "all") return;
			p.textContent = `${counts[boxType] || 0} available`;
		});
	}

	function updateTotalPoints() {
		if (!totalPointsEl) return;
		const total = taskCards.reduce((sum, card) => {
			if (card.style.display === "none") return sum;
			const pointsText = card.querySelector(".task-points strong")?.textContent;
			const points = Number.parseInt(pointsText || "", 10);
			return Number.isFinite(points) ? sum + points : sum;
		}, 0);
		totalPointsEl.textContent = String(total);
	}

	function updateVisibleCount() {
		const visibleCount = taskCards.reduce(
			(count, card) => (card.style.display === "none" ? count : count + 1),
			0
		);
		const membersCount = Number.parseInt(heroMembersStrong?.textContent || "0", 10);
		setHeroStats(visibleCount, Number.isFinite(membersCount) ? membersCount : 0);
	}

	function applyFilter(type) {
		const filterType = normalize(type || "all");
		taskCards.forEach((card) => {
			const cardType = normalize(card.getAttribute("data-type") || "all");
			card.style.display = filterType === "all" || cardType === filterType ? "" : "none";
		});
		updateVisibleCount();
		updateTotalPoints();
	}

	function formatHours(hours) {
		const n = Number(hours);
		if (!Number.isFinite(n) || n <= 0) return "";
		return `${n} hour${n === 1 ? "" : "s"}`;
	}

	function createTaskCard(task) {
		const type = normalize(task?.type || "all");
		const points = Number(task?.points);
		const timeText = formatHours(task?.timeHours);
		const frequency = titleCase(task?.frequency);
		const spots = Number(task?.spots);

		const card = document.createElement("div");
		card.className = "task-card";
		card.setAttribute("data-type", type);
		card.innerHTML = `
			<div class="card-top">
				<div class="task-title-block">
					<h4>${safeText(task?.name)}</h4>
					<span class="task-type ${type}">${titleCase(type) || "Task"}</span>
				</div>
				<div class="task-points"><strong>${Number.isFinite(points) ? points : 0}</strong><span>points</span></div>
			</div>
			<p>${safeText(task?.description)}</p>
			<div class="card-meta">
				${timeText ? `<span>${timeText}</span>` : ""}
				${frequency ? `<span>${frequency}</span>` : ""}
				${Number.isFinite(spots) ? `<span>${spots} spots</span>` : ""}
			</div>
		`;
		return card;
	}

	function renderFromData(data) {
		if (!data) {
			showLoadError();
			return;
		}

		const tasks = Array.isArray(data.communalTasks) ? data.communalTasks : [];
		const membersCount = Number.isFinite(Number(data.count))
			? Number(data.count)
			: Array.isArray(data.residents)
				? data.residents.length
				: 0;

		if (taskGrid) {
			taskGrid.innerHTML = "";
			tasks.forEach((t) => taskGrid.appendChild(createTaskCard(t)));
		}
		taskCards = Array.from(document.querySelectorAll(".task-card"));

		setHeroStats(tasks.length, membersCount);
		updateCategoryCounts();
	}

	categoryBoxes.forEach((box) => {
		box.setAttribute("role", "button");
		box.setAttribute("tabindex", "0");
		box.setAttribute("aria-pressed", "false");

		const activate = () => {
			setActiveCategory(box);
			applyFilter(box.getAttribute("data-type") || "all");
		};

		box.addEventListener("click", activate);
		box.addEventListener("keydown", (event) => {
			if (event.key === "Enter" || event.key === " ") {
				event.preventDefault();
				activate();
			}
		});
	});

	const init = async () => {
		const { data, source, error } = await loadCommunityData();
		if (!data && source === "none") {
			console.error("CloverNet: Failed to load data.json for Tasks", error);
		}
		renderFromData(data);
		const defaultBox =
			document.querySelector('.categories .cat-box[data-type="all"]') || categoryBoxes[0];
		if (defaultBox) {
			setActiveCategory(defaultBox);
			applyFilter(defaultBox.getAttribute("data-type") || "all");
		}
	};

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
