/**
 * ReelCounter Design & Animation Playground Controller
 */
(function (root) {
  const ns = root.ReelPlayground;

  const state = {
    activeModule: "watcher-emoji",
    activeView: "studio",
    skinId: "classic-orb",
    skinCategory: "all",
    expressionId: "calm",
    skinOverrides: {},
    avatarConfig: {
      skinTone: "warm",
      hairColor: "charcoal",
      faceShape: "round",
      faceFeature: "none",
      boyHair: "spiky",
      girlHair: "bob",
    },
    tuning: { ...ns.DEFAULT_TUNING },
    lightStage: false,
    simApp: "Instagram",
    autoMatchAppLogo: false,
    simReels: 6,
    simSeconds: 138,
    storyPlaying: false,
    storyIndex: 0,
    autoCycle: false,
  };

  let heroRig = null;
  let pillRig = null;
  let compareOld = null;
  let compareNew = null;
  let compareOpt = null;
  const seqSkinRigs = []; // { type: 'legacy'|'rig', id, instance, tileEl }
  const seqExprRigs = []; // { exprId, instance, tileEl }

  let storyTimer = null;
  let autoCycleTimer = null;
  let simClockTimer = null;

  function $(sel) {
    return document.querySelector(sel);
  }
  function $$(sel) {
    return Array.from(document.querySelectorAll(sel));
  }

  function allNewRigs() {
    const list = [heroRig, pillRig, compareNew, compareOpt];
    for (const item of seqSkinRigs) {
      if (item.type === "rig") list.push(item.instance);
    }
    for (const item of seqExprRigs) {
      list.push(item.instance);
    }
    return list.filter(Boolean);
  }

  function syncStateToRigs() {
    const expr = ns.EXPRESSIONS[state.expressionId] || ns.EXPRESSIONS.calm;
    const skin = ns.SKINS[state.skinId] || ns.SKINS["classic-orb"];

    for (const rig of allNewRigs()) {
      rig.setTuning(state.tuning);
      rig.setSkinOverrides(state.skinOverrides);
      rig.setAvatarConfig(state.avatarConfig);
    }

    syncAvatarCustomizerUI();

    if (heroRig) {
      heroRig.setSkin(state.skinId);
      heroRig.setExpression(state.expressionId);
    }
    if (pillRig) {
      pillRig.setSkin(state.skinId);
      pillRig.setExpression(state.expressionId);
    }
    if (compareNew) {
      compareNew.setSkin(state.skinId);
      compareNew.setExpression(state.expressionId);
    }
    if (compareOpt) {
      compareOpt.setSkin(state.skinId);
      compareOpt.setExpression(state.expressionId);
    }
    if (compareOld) {
      compareOld.setStatusLevel(expr.pose.statusTier);
    }

    // Sequence expression tiles follow the active skin
    for (const item of seqExprRigs) {
      item.instance.setSkin(state.skinId);
      item.tileEl.classList.toggle("active", item.exprId === state.expressionId);
    }

    // Sequence skin tiles follow the active expression
    for (const item of seqSkinRigs) {
      if (item.type === "rig") {
        item.instance.setExpression(state.expressionId);
        if (item.isOptDemo) {
          item.instance.setSkin(state.skinId);
        }
        item.tileEl.classList.toggle("active", !item.isOptDemo && item.id === state.skinId);
      } else {
        item.instance.setStatusLevel(expr.pose.statusTier);
      }
    }

    // Update UI labels
    const verTag = state.tuning.optimizedMode ? "v03 Cheap" : "v02 Rich";
    $("#stage-status-badge").textContent = `${verTag} · ${skin.name} · ${expr.label}`;
    const optBtn = $("#btn-opt-toggle");
    if (optBtn) {
      optBtn.textContent = state.tuning.optimizedMode ? "Render: Cheap (No-Bloom)" : "Render: Rich FX";
      optBtn.classList.toggle("opt-active", state.tuning.optimizedMode);
    }
    const optChk = $("#chk-optimized");
    if (optChk) optChk.checked = state.tuning.optimizedMode;
    $("#expr-hint-label").textContent = expr.reelHint;

    const pill = $("#island-pill");
    pill.classList.remove("warn", "danger");
    if (expr.pose.statusTier === 1) pill.classList.add("warn");
    if (expr.pose.statusTier === 2) pill.classList.add("danger");

    const timerEl = $("#pill-timer");
    timerEl.style.color =
      expr.pose.statusTier === 2
        ? "var(--coral)"
        : expr.pose.statusTier === 1
        ? "var(--amber)"
        : "var(--emerald)";

    $("#pill-reels").textContent = `${state.simReels} reels`;
    $("#pill-app").textContent = state.simApp;

    // Inspector active buttons
    $$(".skin-btn").forEach((b) => b.classList.toggle("active", b.dataset.skin === state.skinId));
    $$(".expr-btn").forEach((b) =>
      b.classList.toggle("active", b.dataset.expr === state.expressionId)
    );
  }

  function syncColorInputsFromSkin() {
    const skin = ns.SKINS[state.skinId];
    const expr = ns.EXPRESSIONS[state.expressionId];
    const tier = expr?.pose.statusTier ?? 0;
    const pal = skin.palettes[tier] || skin.palettes[0];
    $("#ov-primary").value = state.skinOverrides.shellPrimary || pal.shellPrimary;
    $("#ov-rim").value = state.skinOverrides.shellRim || pal.shellRim;
    $("#ov-sclera").value = state.skinOverrides.sclera || pal.sclera;
    $("#ov-ink").value = state.skinOverrides.ink || pal.ink;
  }

  function updateLoopVisibility() {
    const isEmojiMod = state.activeModule === "watcher-emoji";
    const v = state.activeView;

    // Stop all first, then start active ones to keep CPU minimal
    [heroRig, pillRig, compareOld, compareNew, compareOpt].forEach((r) => r && r.stop());
    seqSkinRigs.forEach((x) => x.instance.stop());
    seqExprRigs.forEach((x) => x.instance.stop());

    if (!isEmojiMod) return;

    if (v === "studio") {
      heroRig.start();
      pillRig.start();
    } else if (v === "compare") {
      compareOld.start();
      compareNew.start();
      compareOpt.start();
    } else if (v === "sequence") {
      seqSkinRigs.forEach((x) => x.instance.start());
      seqExprRigs.forEach((x) => x.instance.start());
    }
  }

  function triggerSwipe(direction = 1) {
    if (direction > 0) {
      state.simReels += 1;
      $("#pill-reels").textContent = `${state.simReels} reels`;
    }
    if (state.activeView === "studio") {
      heroRig.triggerScrollWatch(direction);
      pillRig.triggerScrollWatch(direction);
    } else if (state.activeView === "compare") {
      compareOld.triggerScrollWatch();
      compareNew.triggerScrollWatch(direction);
      compareOpt.triggerScrollWatch(direction);
    } else if (state.activeView === "sequence") {
      seqSkinRigs.forEach((x) => x.instance.triggerScrollWatch(direction));
      seqExprRigs.forEach((x) => x.instance.triggerScrollWatch(direction));
    }
  }

  function renderSkinCategoryGrid() {
    const catTabs = $("#skin-cat-tabs");
    const skinContainer = $("#skin-grid");
    if (!catTabs || !skinContainer) return;

    const cats = [{ id: "all", label: "All" }, ...ns.SKIN_CATEGORIES];
    catTabs.innerHTML = "";
    for (const c of cats) {
      const btn = document.createElement("button");
      btn.className = "cat-tab" + (state.skinCategory === c.id ? " active" : "");
      btn.textContent = c.label;
      btn.addEventListener("click", () => {
        state.skinCategory = c.id;
        renderSkinCategoryGrid();
        syncStateToRigs();
      });
      catTabs.appendChild(btn);
    }

    skinContainer.innerHTML = "";
    const visibleCats =
      state.skinCategory === "all"
        ? ns.SKIN_CATEGORIES
        : ns.SKIN_CATEGORIES.filter((c) => c.id === state.skinCategory);

    for (const cat of visibleCats) {
      const group = document.createElement("div");
      group.className = "skin-cat-group";

      const heading = document.createElement("div");
      heading.className = "skin-cat-heading";
      heading.textContent = cat.title;
      group.appendChild(heading);

      const grid = document.createElement("div");
      grid.className = "skin-grid";
      for (const id of cat.skins) {
        const skin = ns.SKINS[id];
        if (!skin) continue;
        const btn = document.createElement("button");
        btn.className = "skin-btn";
        btn.dataset.skin = id;
        btn.innerHTML = `<span class="skin-btn-name">${skin.name}</span><span class="skin-btn-badge">${skin.badge}</span>`;
        btn.title = skin.tagline;
        btn.addEventListener("click", () => {
          state.skinId = id;
          state.autoMatchAppLogo = false;
          const autoChk = $("#chk-auto-app");
          if (autoChk) autoChk.checked = false;
          state.skinOverrides = {};
          syncColorInputsFromSkin();
          syncStateToRigs();
        });
        grid.appendChild(btn);
      }
      group.appendChild(grid);
      skinContainer.appendChild(group);
    }
    $("#skin-count-label").textContent = `${ns.SKIN_ORDER.length} Skins`;
  }

  function buildInspectorLists() {
    renderSkinCategoryGrid();

    const exprGrid = $("#expr-grid");
    exprGrid.innerHTML = "";
    for (const id of ns.EXPRESSION_ORDER) {
      const expr = ns.EXPRESSIONS[id];
      const btn = document.createElement("button");
      btn.className = "expr-btn";
      btn.dataset.expr = id;
      btn.innerHTML = `<span>${expr.emoji}</span><span>${expr.label}</span>`;
      btn.title = expr.description;
      btn.addEventListener("click", () => {
        stopStorySequence();
        state.expressionId = id;
        syncColorInputsFromSkin();
        syncStateToRigs();
      });
      exprGrid.appendChild(btn);
    }
  }

  function syncAvatarCustomizerUI() {
    const isBoy = state.skinId === "boy-avatar";
    const isGirl = state.skinId === "girl-avatar";
    const panel = $("#avatar-customizer-panel");
    if (!panel) return;
    panel.classList.toggle("hidden", !isBoy && !isGirl);
    if (!isBoy && !isGirl) return;

    $("#btn-face-boy").classList.toggle("active", isBoy);
    $("#btn-face-girl").classList.toggle("active", isGirl);

    const av = state.avatarConfig;
    const opts = ns.AVATAR_OPTIONS;

    const tonesRow = $("#avatar-tones");
    tonesRow.innerHTML = "";
    Object.values(opts.skinTones).forEach((t) => {
      const b = document.createElement("button");
      b.className = "swatch-btn" + (av.skinTone === t.id ? " active" : "");
      b.style.background = t.base;
      b.title = `Skin tone: ${t.label}`;
      b.addEventListener("click", () => {
        state.avatarConfig.skinTone = t.id;
        syncStateToRigs();
      });
      tonesRow.appendChild(b);
    });

    const hairColorRow = $("#avatar-hair-colors");
    hairColorRow.innerHTML = "";
    Object.values(opts.hairColors).forEach((c) => {
      const b = document.createElement("button");
      b.className = "swatch-btn" + (av.hairColor === c.id ? " active" : "");
      b.style.background = c.base;
      b.title = `Hair color: ${c.label}`;
      b.addEventListener("click", () => {
        state.avatarConfig.hairColor = c.id;
        syncStateToRigs();
      });
      hairColorRow.appendChild(b);
    });

    const shapesRow = $("#avatar-shapes");
    shapesRow.innerHTML = "";
    Object.values(opts.faceShapes).forEach((s) => {
      const b = document.createElement("button");
      b.className = "chip-btn" + (av.faceShape === s.id ? " active" : "");
      b.textContent = s.label;
      b.addEventListener("click", () => {
        state.avatarConfig.faceShape = s.id;
        syncStateToRigs();
      });
      shapesRow.appendChild(b);
    });

    const featuresRow = $("#avatar-features");
    if (featuresRow) {
      featuresRow.innerHTML = "";
      Object.values(opts.faceFeatures).forEach((f) => {
        const b = document.createElement("button");
        b.className = "chip-btn" + (av.faceFeature === f.id ? " active" : "");
        b.textContent = f.label;
        b.addEventListener("click", () => {
          state.avatarConfig.faceFeature = f.id;
          syncStateToRigs();
        });
        featuresRow.appendChild(b);
      });
    }

    const hairsRow = $("#avatar-hairs");
    hairsRow.innerHTML = "";
    const hairMap = isGirl ? opts.girlHairs : opts.boyHairs;
    const hairKey = isGirl ? "girlHair" : "boyHair";
    Object.values(hairMap).forEach((h) => {
      const b = document.createElement("button");
      b.className = "chip-btn" + (av[hairKey] === h.id ? " active" : "");
      b.textContent = h.label;
      b.addEventListener("click", () => {
        state.avatarConfig[hairKey] = h.id;
        syncStateToRigs();
      });
      hairsRow.appendChild(b);
    });
  }

  function buildSequenceView() {
    const skinsGrid = $("#sequence-skins-grid");
    skinsGrid.innerHTML = "";
    seqSkinRigs.length = 0;

    // First tile in evolution sequence: v01 Legacy App implementation
    {
      const tile = document.createElement("div");
      tile.className = "seq-tile";
      const cvs = document.createElement("canvas");
      const nameEl = document.createElement("div");
      nameEl.className = "seq-tile-name";
      nameEl.textContent = "00 · v1 Legacy";
      const subEl = document.createElement("div");
      subEl.className = "seq-tile-sub";
      subEl.textContent = "Original App Code";
      tile.append(cvs, nameEl, subEl);
      skinsGrid.appendChild(tile);

      const inst = new ns.LegacyWatcherInstance(cvs);
      tile.addEventListener("click", () => inst.triggerScrollWatch());
      seqSkinRigs.push({ type: "legacy", id: "legacy-code", instance: inst, tileEl: tile });
    }

    // All pluggable v02 skins in sequence
    ns.SKIN_ORDER.forEach((skinId, idx) => {
      const skin = ns.SKINS[skinId];
      const tile = document.createElement("div");
      tile.className = "seq-tile";
      const cvs = document.createElement("canvas");
      const nameEl = document.createElement("div");
      nameEl.className = "seq-tile-name";
      nameEl.textContent = `${String(idx + 1).padStart(2, "0")} · ${skin.name}`;
      const subEl = document.createElement("div");
      subEl.className = "seq-tile-sub";
      subEl.textContent = skin.badge;
      tile.append(cvs, nameEl, subEl);
      skinsGrid.appendChild(tile);

      const inst = new ns.WatcherRigInstance(cvs, {
        skinId,
        expressionId: state.expressionId,
        tuning: { ...state.tuning, cursorFollow: false },
      });
      tile.addEventListener("click", () => {
        state.skinId = skinId;
        state.skinOverrides = {};
        syncColorInputsFromSkin();
        syncStateToRigs();
        inst.triggerScrollWatch(1);
      });
      seqSkinRigs.push({ type: "rig", id: skinId, instance: inst, tileEl: tile });
    });

    // Final evolution tile: v03 Battery-Optimized (Cheap) on active skin
    {
      const tile = document.createElement("div");
      tile.className = "seq-tile";
      const cvs = document.createElement("canvas");
      const nameEl = document.createElement("div");
      nameEl.className = "seq-tile-name";
      nameEl.textContent = `${String(ns.SKIN_ORDER.length + 1).padStart(2, "0")} · v3 Optimized`;
      const subEl = document.createElement("div");
      subEl.className = "seq-tile-sub";
      subEl.textContent = "Zero Bloom / Cheap";
      tile.append(cvs, nameEl, subEl);
      skinsGrid.appendChild(tile);

      const inst = new ns.WatcherRigInstance(cvs, {
        skinId: state.skinId,
        expressionId: state.expressionId,
        optimizedOverride: true,
        tuning: { ...state.tuning, cursorFollow: false },
      });
      tile.addEventListener("click", () => {
        state.tuning.optimizedMode = !state.tuning.optimizedMode;
        syncStateToRigs();
        inst.triggerScrollWatch(1);
      });
      seqSkinRigs.push({
        type: "rig",
        id: "v3-optimized",
        isOptDemo: true,
        instance: inst,
        tileEl: tile,
      });
    }

    // All 10 universal expressions rendered with the currently selected skin
    const exprGrid = $("#sequence-expr-grid");
    exprGrid.innerHTML = "";
    seqExprRigs.length = 0;

    ns.EXPRESSION_ORDER.forEach((exprId, idx) => {
      const expr = ns.EXPRESSIONS[exprId];
      const tile = document.createElement("div");
      tile.className = "seq-tile";
      const cvs = document.createElement("canvas");
      const nameEl = document.createElement("div");
      nameEl.className = "seq-tile-name";
      nameEl.textContent = `${expr.emoji} ${expr.label}`;
      const subEl = document.createElement("div");
      subEl.className = "seq-tile-sub";
      subEl.textContent = `Step ${idx + 1} · Tier ${expr.pose.statusTier}`;
      tile.append(cvs, nameEl, subEl);
      exprGrid.appendChild(tile);

      const inst = new ns.WatcherRigInstance(cvs, {
        skinId: state.skinId,
        expressionId: exprId,
        tuning: { ...state.tuning, cursorFollow: false },
      });
      tile.addEventListener("click", () => {
        state.expressionId = exprId;
        syncColorInputsFromSkin();
        syncStateToRigs();
        inst.triggerStartle();
      });
      seqExprRigs.push({ exprId, instance: inst, tileEl: tile });
    });
  }

  function startStorySequence() {
    if (state.storyPlaying) {
      stopStorySequence();
      return;
    }
    state.storyPlaying = true;
    state.storyIndex = 0;
    const btn = $("#btn-story-play");
    btn.classList.add("playing");
    btn.textContent = "⏸ Pause Sequence";
    $("#story-banner").classList.remove("hidden");

    const runStep = () => {
      if (!state.storyPlaying) return;
      const step = ns.DOOMSCROLL_SEQUENCE[state.storyIndex];
      state.expressionId = step.expression;
      state.simReels = step.reels;
      syncColorInputsFromSkin();
      syncStateToRigs();
      $("#story-banner-text").textContent = `Step ${state.storyIndex + 1}/${
        ns.DOOMSCROLL_SEQUENCE.length
      } · Reel #${step.reels} — ${step.note}`;
      if (step.scroll) {
        heroRig.triggerScrollWatch(1);
        pillRig.triggerScrollWatch(1);
      }
      state.storyIndex = (state.storyIndex + 1) % ns.DOOMSCROLL_SEQUENCE.length;
    };

    runStep();
    storyTimer = setInterval(runStep, 1900);
  }

  function stopStorySequence() {
    state.storyPlaying = false;
    if (storyTimer) {
      clearInterval(storyTimer);
      storyTimer = null;
    }
    const btn = $("#btn-story-play");
    btn.classList.remove("playing");
    btn.textContent = "▶ Play Doomscroll Sequence";
    $("#story-banner").classList.add("hidden");
  }

  function setupPointerTracking() {
    const heroCanvas = $("#hero-canvas");
    const stageCard = $("#hero-stage-card");
    const updateFromEvent = (clientX, clientY) => {
      if (!state.tuning.cursorFollow) return;
      const rect = heroCanvas.getBoundingClientRect();
      if (!rect.width) return;
      const cx = rect.left + rect.width / 2;
      const cy = rect.top + rect.height / 2;
      const nx = (clientX - cx) / (rect.width * 1.1);
      const ny = (clientY - cy) / (rect.height * 1.1);
      heroRig.setPointerTarget(nx, ny, true);
      pillRig.setPointerTarget(nx, ny, true);
      if (compareNew) compareNew.setPointerTarget(nx, ny, true);
      if (compareOpt) compareOpt.setPointerTarget(nx, ny, true);
    };

    stageCard.addEventListener("pointermove", (e) => {
      updateFromEvent(e.clientX, e.clientY);
    });

    stageCard.addEventListener("pointerleave", () => {
      heroRig.setPointerTarget(0, 0, false);
      pillRig.setPointerTarget(0, 0, false);
      if (compareNew) compareNew.setPointerTarget(0, 0, false);
      if (compareOpt) compareOpt.setPointerTarget(0, 0, false);
    });

    heroCanvas.addEventListener("click", () => {
      heroRig.triggerStartle();
      pillRig.triggerStartle();
    });

    heroCanvas.addEventListener(
      "wheel",
      (e) => {
        e.preventDefault();
        triggerSwipe(e.deltaY >= 0 ? 1 : -1);
      },
      { passive: false }
    );
  }

  function bindControls() {
    // Module switcher
    $$(".tab-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.activeModule = btn.dataset.module;
        $$(".tab-btn").forEach((b) => b.classList.toggle("active", b === btn));
        $("#module-watcher-emoji").classList.toggle(
          "hidden",
          state.activeModule !== "watcher-emoji"
        );
        $("#module-future-lab").classList.toggle("hidden", state.activeModule !== "future-lab");
        updateLoopVisibility();
      });
    });

    // View switcher
    $$(".segmented [data-view]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.activeView = btn.dataset.view;
        $$(".segmented [data-view]").forEach((b) => b.classList.toggle("active", b === btn));
        $("#view-studio").classList.toggle("hidden", state.activeView !== "studio");
        $("#view-compare").classList.toggle("hidden", state.activeView !== "compare");
        $("#view-sequence").classList.toggle("hidden", state.activeView !== "sequence");
        updateLoopVisibility();
      });
    });

    // Stage controls
    $("#btn-opt-toggle").addEventListener("click", () => {
      state.tuning.optimizedMode = !state.tuning.optimizedMode;
      syncStateToRigs();
    });
    $("#btn-stage-theme").addEventListener("click", () => {
      state.lightStage = !state.lightStage;
      $("#hero-stage-card").classList.toggle("light-stage", state.lightStage);
    });

    $("#btn-scroll-up").addEventListener("click", () => triggerSwipe(1));
    $("#btn-scroll-down").addEventListener("click", () => triggerSwipe(-1));
    $("#btn-blink").addEventListener("click", () => {
      heroRig.triggerBlink(false);
      pillRig.triggerBlink(false);
    });
    $("#btn-wink").addEventListener("click", () => {
      heroRig.triggerWink(1);
      pillRig.triggerWink(1);
    });
    $("#btn-startle").addEventListener("click", () => {
      heroRig.triggerStartle();
      pillRig.triggerStartle();
    });
    $("#btn-story-play").addEventListener("click", startStorySequence);
    $("#btn-story-stop").addEventListener("click", stopStorySequence);

    // Dynamic Island app buttons + Auto-Match App Logo
    const autoAppChk = $("#chk-auto-app");
    if (autoAppChk) {
      autoAppChk.addEventListener("change", (e) => {
        state.autoMatchAppLogo = e.target.checked;
        if (state.autoMatchAppLogo && ns.SOCIAL_APP_SKIN_MAP[state.simApp]) {
          state.skinId = ns.SOCIAL_APP_SKIN_MAP[state.simApp];
          state.skinOverrides = {};
          syncColorInputsFromSkin();
        }
        syncStateToRigs();
      });
    }

    $$(".app-switch").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.simApp = btn.dataset.app;
        $$(".app-switch").forEach((b) => b.classList.toggle("active", b === btn));
        if (state.autoMatchAppLogo && ns.SOCIAL_APP_SKIN_MAP[state.simApp]) {
          state.skinId = ns.SOCIAL_APP_SKIN_MAP[state.simApp];
          state.skinOverrides = {};
          syncColorInputsFromSkin();
        }
        syncStateToRigs();
      });
    });

    // Face Category Boy / Girl quick switch
    $("#btn-face-boy").addEventListener("click", () => {
      state.skinId = "boy-avatar";
      state.skinOverrides = {};
      syncColorInputsFromSkin();
      syncStateToRigs();
    });
    $("#btn-face-girl").addEventListener("click", () => {
      state.skinId = "girl-avatar";
      state.skinOverrides = {};
      syncColorInputsFromSkin();
      syncStateToRigs();
    });

    // Compare view controls
    $("#btn-compare-swipe").addEventListener("click", () => triggerSwipe(1));
    $("#btn-compare-blink").addEventListener("click", () => {
      compareOld.triggerBlink();
      compareNew.triggerBlink();
      compareOpt.triggerBlink();
    });
    $$(".compare-tier").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tier = Number(btn.dataset.tier);
        const map = { 0: "calm", 1: "worried", 2: "angry" };
        state.expressionId = map[tier] || "calm";
        syncColorInputsFromSkin();
        syncStateToRigs();
      });
    });

    $("#btn-seq-swipe-all").addEventListener("click", () => triggerSwipe(1));

    // Skin color overrides
    const colorMap = [
      ["#ov-primary", "shellPrimary"],
      ["#ov-rim", "shellRim"],
      ["#ov-sclera", "sclera"],
      ["#ov-ink", "ink"],
    ];
    for (const [sel, key] of colorMap) {
      $(sel).addEventListener("input", (e) => {
        state.skinOverrides[key] = e.target.value;
        syncStateToRigs();
      });
    }
    $("#btn-reset-colors").addEventListener("click", () => {
      state.skinOverrides = {};
      syncColorInputsFromSkin();
      syncStateToRigs();
    });

    // Toggles
    $("#chk-optimized").addEventListener("change", (e) => {
      state.tuning.optimizedMode = e.target.checked;
      syncStateToRigs();
    });
    $("#chk-cursor").addEventListener("change", (e) => {
      state.tuning.cursorFollow = e.target.checked;
      if (!e.target.checked) {
        heroRig.setPointerTarget(0, 0, false);
        pillRig.setPointerTarget(0, 0, false);
      }
      syncStateToRigs();
    });
    $("#chk-idle").addEventListener("change", (e) => {
      state.tuning.idleLife = e.target.checked;
      syncStateToRigs();
    });
    $("#chk-guides").addEventListener("change", (e) => {
      state.tuning.showRigGuides = e.target.checked;
      syncStateToRigs();
    });
    $("#chk-auto-cycle").addEventListener("change", (e) => {
      state.autoCycle = e.target.checked;
      if (autoCycleTimer) {
        clearInterval(autoCycleTimer);
        autoCycleTimer = null;
      }
      if (state.autoCycle) {
        autoCycleTimer = setInterval(() => {
          const idx = ns.EXPRESSION_ORDER.indexOf(state.expressionId);
          state.expressionId = ns.EXPRESSION_ORDER[(idx + 1) % ns.EXPRESSION_ORDER.length];
          syncColorInputsFromSkin();
          syncStateToRigs();
        }, 2000);
      }
    });

    // Sliders
    $("#rng-stiffness").addEventListener("input", (e) => {
      state.tuning.gazeStiffness = Number(e.target.value);
      syncStateToRigs();
    });
    $("#rng-scroll-ms").addEventListener("input", (e) => {
      state.tuning.scrollDurationMs = Number(e.target.value);
      syncStateToRigs();
    });
    $("#rng-squash").addEventListener("input", (e) => {
      state.tuning.squashFactor = Number(e.target.value);
      syncStateToRigs();
    });
    $("#rng-glow").addEventListener("input", (e) => {
      state.tuning.glowStrength = Number(e.target.value);
      syncStateToRigs();
    });

    // Export preset JSON for porting to Kotlin
    $("#btn-export-config").addEventListener("click", async () => {
      const payload = {
        skinId: state.skinId,
        expressionId: state.expressionId,
        skinOverrides: state.skinOverrides,
        avatarConfig: state.avatarConfig,
        tuning: state.tuning,
      };
      const json = JSON.stringify(payload, null, 2);
      const toast = $("#export-toast");
      try {
        if (navigator.clipboard && navigator.clipboard.writeText) {
          await navigator.clipboard.writeText(json);
          toast.textContent = "Copied preset JSON to clipboard — ready to port!";
        } else {
          toast.textContent = json;
        }
      } catch {
        toast.textContent = "Preset ready (check console for JSON).";
        console.log("ReelCounter Watcher Preset:", json);
      }
      setTimeout(() => {
        toast.textContent = "";
      }, 3200);
    });

    // Keyboard shortcuts
    window.addEventListener("keydown", (e) => {
      if (e.target && (e.target.tagName === "INPUT" || e.target.tagName === "TEXTAREA")) return;
      if (e.code === "Space" || e.code === "ArrowUp") {
        e.preventDefault();
        triggerSwipe(1);
      } else if (e.code === "ArrowDown") {
        e.preventDefault();
        triggerSwipe(-1);
      } else if (e.key === "b" || e.key === "B") {
        heroRig.triggerBlink(false);
        pillRig.triggerBlink(false);
      } else if (e.key === "s" || e.key === "S") {
        const idx = ns.SKIN_ORDER.indexOf(state.skinId);
        state.skinId = ns.SKIN_ORDER[(idx + 1) % ns.SKIN_ORDER.length];
        state.skinOverrides = {};
        syncColorInputsFromSkin();
        syncStateToRigs();
      } else if (e.key >= "1" && e.key <= "9") {
        const idx = Number(e.key) - 1;
        if (ns.EXPRESSION_ORDER[idx]) {
          stopStorySequence();
          state.expressionId = ns.EXPRESSION_ORDER[idx];
          syncColorInputsFromSkin();
          syncStateToRigs();
        }
      }
    });
  }

  function startPillClock() {
    simClockTimer = setInterval(() => {
      state.simSeconds += 1;
      const mins = String(Math.floor(state.simSeconds / 60)).padStart(2, "0");
      const secs = String(state.simSeconds % 60).padStart(2, "0");
      const el = $("#pill-timer");
      if (el) el.textContent = `${mins}:${secs}`;
    }, 1000);
  }

  function init() {
    heroRig = new ns.WatcherRigInstance($("#hero-canvas"), {
      skinId: state.skinId,
      expressionId: state.expressionId,
      tuning: state.tuning,
    });
    pillRig = new ns.WatcherRigInstance($("#pill-canvas"), {
      skinId: state.skinId,
      expressionId: state.expressionId,
      tuning: { ...state.tuning, showRigGuides: false },
    });
    compareOld = new ns.LegacyWatcherInstance($("#compare-old-canvas"));
    compareNew = new ns.WatcherRigInstance($("#compare-new-canvas"), {
      skinId: state.skinId,
      expressionId: state.expressionId,
      optimizedOverride: false,
      tuning: state.tuning,
    });
    compareOpt = new ns.WatcherRigInstance($("#compare-opt-canvas"), {
      skinId: state.skinId,
      expressionId: state.expressionId,
      optimizedOverride: true,
      tuning: state.tuning,
    });

    buildInspectorLists();
    buildSequenceView();
    bindControls();
    setupPointerTracking();
    syncColorInputsFromSkin();
    syncStateToRigs();
    updateLoopVisibility();
    startPillClock();
  }

  window.addEventListener("DOMContentLoaded", init);
})(window);
