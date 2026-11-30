/**
 * Universal Live Face Rig Engine (v02)
 * Renders sculpted eyes, eyelids, pupils, brows, mouth, micro-expressions, and spring physics
 * inside ANY outer skin's normalized faceBox. Zero skin-specific animation branches!
 */
(function (root) {
  const ns = (root.ReelPlayground = root.ReelPlayground || {});

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function lerp(a, b, t) {
    return a + (b - a) * t;
  }

  class Spring {
    constructor(value = 0, stiffness = 260, damping = 20) {
      this.value = value;
      this.target = value;
      this.velocity = 0;
      this.stiffness = stiffness;
      this.damping = damping;
    }

    step(dt) {
      const force = (this.target - this.value) * this.stiffness;
      this.velocity += force * dt;
      this.velocity *= Math.exp(-this.damping * dt);
      this.value += this.velocity * dt;
      return this.value;
    }

    impulse(v) {
      this.velocity += v;
    }
  }

  const DEFAULT_TUNING = {
    gazeStiffness: 290,
    gazeDamping: 22,
    poseSpeed: 12,
    scrollDurationMs: 460,
    squashFactor: 1.0,
    glowStrength: 0.75,
    idleLife: true,
    cursorFollow: true,
    blinkIntervalMs: 3800,
    showRigGuides: false,
    optimizedMode: false,
  };

  class WatcherRigInstance {
    constructor(canvas, options = {}) {
      this.canvas = canvas;
      this.ctx = canvas.getContext("2d");

      this.skinId = options.skinId || "classic-orb";
      this.expressionId = options.expressionId || "calm";
      this.tuning = { ...DEFAULT_TUNING, ...(options.tuning || {}) };
      this.skinOverrides = options.skinOverrides || {};
      this.avatarConfig = options.avatarConfig || {};
      this.statusOverride = options.statusOverride ?? null;
      this.optimizedOverride = options.optimizedOverride ?? null;

      const initialPose = ns.EXPRESSIONS[this.expressionId]?.pose || ns.BASE_POSE;
      this.pose = { ...initialPose };

      this.gazeX = new Spring(initialPose.gazeX, this.tuning.gazeStiffness, this.tuning.gazeDamping);
      this.gazeY = new Spring(initialPose.gazeY, this.tuning.gazeStiffness, this.tuning.gazeDamping);
      this.headLift = new Spring(0, 320, 18);
      this.headTilt = new Spring(0, 220, 16);
      this.squash = new Spring(0, 360, 17);

      this.pointerActive = false;
      this.pointerX = 0;
      this.pointerY = 0;

      this._scrollActive = false;
      this._scrollStart = 0;
      this._scrollDir = 1;

      this._blinkPhase = 0;
      this._blinkElapsed = 0;
      this._blinkDuration = 155;
      this._doubleBlinkPending = false;
      this._nextBlinkAt = performance.now() + 1800 + Math.random() * 2000;
      this._winkSide = 0;
      this._winkUntil = 0;

      this._saccadeX = 0;
      this._saccadeY = 0;
      this._nextSaccadeAt = performance.now() + 1200;
      this._startleUntil = 0;

      this._rafId = null;
      this._lastNow = performance.now();
    }

    setSkin(skinId) {
      if (ns.SKINS[skinId]) this.skinId = skinId;
    }

    setExpression(expressionId) {
      if (ns.EXPRESSIONS[expressionId]) {
        this.expressionId = expressionId;
      }
    }

    setTuning(partial) {
      Object.assign(this.tuning, partial);
      this.gazeX.stiffness = this.tuning.gazeStiffness;
      this.gazeX.damping = this.tuning.gazeDamping;
      this.gazeY.stiffness = this.tuning.gazeStiffness;
      this.gazeY.damping = this.tuning.gazeDamping;
    }

    setSkinOverrides(overrides) {
      this.skinOverrides = { ...(overrides || {}) };
    }

    setAvatarConfig(config) {
      this.avatarConfig = { ...(config || {}) };
    }

    setPointerTarget(normX, normY, active = true) {
      this.pointerActive = active;
      this.pointerX = clamp(normX, -1, 1);
      this.pointerY = clamp(normY, -1, 1);
    }

    triggerScrollWatch(direction = 1) {
      this._scrollActive = true;
      this._scrollStart = performance.now();
      this._scrollDir = direction >= 0 ? 1 : -1;
      this.squash.impulse(3.8 * this.tuning.squashFactor);
      this.headTilt.impulse((Math.random() - 0.5) * 1.4);
    }

    triggerBlink(doubleBlink = false) {
      this._blinkPhase = 1;
      this._blinkElapsed = 0;
      this._doubleBlinkPending = doubleBlink;
    }

    triggerWink(side = 1) {
      this._winkSide = side >= 0 ? 1 : -1;
      this._winkUntil = performance.now() + 420;
      this.squash.impulse(1.8 * this.tuning.squashFactor);
    }

    triggerStartle() {
      this._startleUntil = performance.now() + 340;
      this.squash.impulse(6.5 * this.tuning.squashFactor);
      this.headLift.impulse(-2.2);
      this.headTilt.impulse((Math.random() > 0.5 ? 1 : -1) * 2.4);
    }

    _resolvePalette(skin, tier) {
      let base = skin.palettes[tier] || skin.palettes[0];
      if ((skin.id === "boy-avatar" || skin.id === "girl-avatar") && ns.AVATAR_OPTIONS) {
        const av = this.avatarConfig || {};
        const hairObj = ns.AVATAR_OPTIONS.hairColors[av.hairColor];
        const toneObj = ns.AVATAR_OPTIONS.skinTones[av.skinTone];
        base = {
          ...base,
          brow: hairObj ? hairObj.base : base.brow,
          blush: toneObj ? toneObj.cheek : base.blush,
        };
      }
      const ov = this.skinOverrides;
      if (!ov || Object.keys(ov).length === 0) return base;
      return {
        ...base,
        shellPrimary: ov.shellPrimary || base.shellPrimary,
        shellSecondary: ov.shellSecondary || ov.shellPrimary || base.shellSecondary,
        shellRim: ov.shellRim || base.shellRim,
        shellGlow: ov.shellPrimary || base.shellGlow,
        ink: ov.ink || base.ink,
        brow: ov.ink || base.brow,
        sclera: ov.sclera || base.sclera,
      };
    }

    step(now) {
      const dt = clamp((now - this._lastNow) / 1000, 0.001, 0.05);
      this._lastNow = now;
      const timeSec = now / 1000;

      const expr = ns.EXPRESSIONS[this.expressionId] || ns.EXPRESSIONS.calm;
      const targetPose = expr.pose;

      const blend = 1 - Math.exp(-this.tuning.poseSpeed * dt);
      for (const key of Object.keys(ns.BASE_POSE)) {
        const tv = targetPose[key];
        if (typeof tv === "number") {
          this.pose[key] = lerp(this.pose[key], tv, blend);
        } else {
          this.pose[key] = tv;
        }
      }

      const energy = clamp(this.pose.energy ?? 1.0, 0.15, 2.0);

      // Autonomous idle micro-saccades (suppressed when sleeping)
      if (this.tuning.idleLife && this.pose.eyeMode === "open" && now >= this._nextSaccadeAt) {
        const sacScale = energy < 0.5 ? 0.12 : 0.24;
        this._saccadeX = (Math.random() - 0.5) * sacScale;
        this._saccadeY = (Math.random() - 0.5) * sacScale * 0.75;
        this._nextSaccadeAt = now + (energy < 0.5 ? 1800 : 1000) + Math.random() * 2000;
      } else if (!this.tuning.idleLife || this.pose.eyeMode !== "open") {
        this._saccadeX = 0;
        this._saccadeY = 0;
      }

      // Autonomous blinking (slower heavy blinks when tired/drowsy)
      if (this.tuning.idleLife && this.pose.eyeMode === "open" && this._blinkPhase === 0 && now >= this._nextBlinkAt) {
        this._blinkDuration = energy < 0.5 ? 290 : 155;
        this.triggerBlink(energy >= 0.6 && Math.random() < 0.22);
        const jitter = 0.65 + Math.random() * 0.8;
        const interval = energy < 0.5 ? this.tuning.blinkIntervalMs * 0.72 : this.tuning.blinkIntervalMs;
        this._nextBlinkAt = now + interval * jitter;
      }

      let blinkOpenness = 1;
      if (this._blinkPhase > 0) {
        this._blinkElapsed += dt * 1000;
        const bt = this._blinkElapsed / this._blinkDuration;
        if (bt >= 1) {
          if (this._doubleBlinkPending) {
            this._doubleBlinkPending = false;
            this._blinkElapsed = 0;
            blinkOpenness = 1;
          } else {
            this._blinkPhase = 0;
            blinkOpenness = 1;
          }
        } else if (bt < 0.42) {
          blinkOpenness = 1 - 0.94 * (bt / 0.42);
        } else {
          blinkOpenness = 0.06 + 0.94 * ((bt - 0.42) / 0.58);
        }
      }

      let desiredX = targetPose.gazeX + this._saccadeX;
      let desiredY = targetPose.gazeY + this._saccadeY;
      let desiredLift = -this.pose.headDroop * 0.35;
      let desiredTilt = 0;
      let scrollBrowLift = 0;

      // Drowsy head-nodding off & catching itself
      if (this.pose.sleepNod > 0.05) {
        const nodCycle = (timeSec * 0.48) % 1;
        // Slow droop down, crisp little wake-up catch
        const droop = nodCycle < 0.78 ? Math.pow(nodCycle / 0.78, 1.8) : 1 - (nodCycle - 0.78) / 0.22;
        desiredLift -= droop * 0.55 * this.pose.sleepNod;
        desiredTilt += droop * 0.08 * this.pose.sleepNod;
      }

      if (this.tuning.cursorFollow && this.pointerActive && this.pose.eyeMode === "open") {
        desiredX = this.pointerX * 0.78;
        desiredY = this.pointerY * 0.78;
        desiredTilt += this.pointerX * 0.08;
      }

      if (this._scrollActive) {
        const dur = Math.max(180, this.tuning.scrollDurationMs);
        const t = (now - this._scrollStart) / dur;
        if (t >= 1) {
          this._scrollActive = false;
        } else {
          const dir = this._scrollDir;
          if (t < 0.42) {
            const p = t / 0.42;
            const ease = 1 - (1 - p) * (1 - p);
            desiredY = lerp(0.32 * dir, -0.82 * dir, ease);
            desiredX = desiredX * (1 - ease * 0.5);
            desiredLift += Math.sin(p * Math.PI) * 0.95;
            scrollBrowLift = -0.35 * Math.sin(p * Math.PI);
          } else if (t < 0.68) {
            const p = (t - 0.42) / 0.26;
            desiredY = lerp(-0.82 * dir, -0.58 * dir, p);
            desiredLift += 0.32 * (1 - p);
            scrollBrowLift = -0.15 * (1 - p);
          } else {
            const p = (t - 0.68) / 0.32;
            const ease = 1 - Math.pow(1 - p, 2);
            desiredY = lerp(-0.58 * dir, targetPose.gazeY, ease);
          }
        }
      }

      const isStartled = now < this._startleUntil;
      if (isStartled) {
        desiredLift += 0.35;
      }

      this.gazeX.target = desiredX;
      this.gazeY.target = desiredY;
      this.headLift.target = desiredLift;
      this.headTilt.target = desiredTilt;
      this.squash.target = 0;

      this.gazeX.step(dt);
      this.gazeY.step(dt);
      this.headLift.step(dt);
      this.headTilt.step(dt);
      this.squash.step(dt);

      const motionEnergy =
        Math.abs(this.gazeX.velocity) * 0.08 +
        Math.abs(this.gazeY.velocity) * 0.08 +
        Math.abs(this.headLift.velocity) * 0.15 +
        Math.abs(this.squash.velocity) * 0.12;

      return {
        now,
        timeSec,
        blinkOpenness,
        scrollBrowLift,
        isStartled,
        winkSide: now < this._winkUntil ? this._winkSide : 0,
        motionEnergy,
        energy,
      };
    }

    renderFrame(frame) {
      const canvas = this.canvas;
      const dpr = window.devicePixelRatio || 1;
      const rect = canvas.getBoundingClientRect();
      const cssW = rect.width || canvas.width;
      const cssH = rect.height || canvas.height;
      const targetW = Math.round(cssW * dpr);
      const targetH = Math.round(cssH * dpr);
      if (canvas.width !== targetW || canvas.height !== targetH) {
        canvas.width = targetW;
        canvas.height = targetH;
      }

      const ctx = this.ctx;
      ctx.save();
      ctx.scale(dpr, dpr);
      ctx.clearRect(0, 0, cssW, cssH);

      const minDim = Math.min(cssW, cssH);
      if (minDim <= 0) {
        ctx.restore();
        return;
      }

      const skin = ns.SKINS[this.skinId] || ns.SKINS["classic-orb"];
      const tier =
        this.statusOverride !== null ? this.statusOverride : Math.round(this.pose.statusTier);
      const pal = this._resolvePalette(skin, tier);
      const optimized =
        this.optimizedOverride !== null ? this.optimizedOverride : Boolean(this.tuning.optimizedMode);

      const breathSpeed = frame.energy < 0.5 ? 1.3 : 2.4;
      const breathAmp = frame.energy < 0.5 ? 0.026 : 0.016;
      const breath = !optimized && this.tuning.idleLife
        ? Math.sin(frame.timeSec * breathSpeed) * breathAmp
        : 0;
      const dizzySway =
        !optimized && this.pose.pupilType === "spiral" ? Math.sin(frame.timeSec * 5.2) * 0.07 : 0;

      // Tense vibration for anger & frustration (skipped in optimized mode)
      const j = optimized ? 0 : this.pose.jitter || 0;
      const jitterX = j > 0.05 ? Math.sin(frame.timeSec * 46) * j * 1.4 : 0;
      const jitterY = j > 0.05 ? Math.cos(frame.timeSec * 54) * j * 1.0 : 0;

      const r = minDim * 0.39;
      const cx = cssW / 2 + jitterX;
      const cy = cssH / 2 - this.headLift.value * r * 0.16 + breath * r * 0.8 + jitterY;

      const sq = optimized ? 0 : clamp(this.squash.value * 0.032, -0.18, 0.22);
      const scaleX = 1 - sq * 0.7 + breath * 0.45;
      const scaleY = 1 + sq - breath * 0.45;
      const tilt = optimized ? 0 : this.headTilt.value + dizzySway;

      const stateForSkin = {
        timeSec: frame.timeSec,
        lookX: this.gazeX.value,
        lookY: this.gazeY.value,
        motionEnergy: frame.motionEnergy,
        glowStrength: optimized ? 0 : this.tuning.glowStrength,
        statusTier: tier,
        optimized,
        avatar: this.avatarConfig,
      };

      ctx.save();
      ctx.translate(cx, cy);
      if (tilt !== 0) ctx.rotate(tilt);
      if (scaleX !== 1 || scaleY !== 1) ctx.scale(scaleX, scaleY);

      const geom = { cx: 0, cy: 0, r };

      // 1. OUTER SKIN SHELL
      skin.drawShell(ctx, geom, stateForSkin, pal);

      // 2. UNIVERSAL LIVE FACE RIG inside skin's faceBox
      const fb = skin.faceBox || { x: 0, y: 0, scale: 1 };
      ctx.save();
      ctx.translate(fb.x * r, (fb.y + this.pose.headDroop * 0.05) * r);
      ctx.scale(fb.scale, fb.scale);

      const effectiveEyeStyle = optimized
        ? { ...(skin.eyeStyle || { useSclera: true }), ledGlow: false }
        : skin.eyeStyle || { useSclera: true };
      this._drawUniversalFace(ctx, r, pal, effectiveEyeStyle, { ...frame, optimized }, fb);

      ctx.restore();

      // 3. OPTIONAL SKIN OVERLAY
      if (typeof skin.drawOverlay === "function") {
        skin.drawOverlay(ctx, geom, stateForSkin, pal);
      }

      if (this.tuning.showRigGuides) {
        this._drawRigGuides(ctx, r, fb);
      }

      ctx.restore();
      ctx.restore();
    }

    _drawUniversalFace(ctx, r, pal, eyeStyle, frame, fb = {}) {
      const p = this.pose;
      const startleBoost = frame.isStartled ? 0.16 : 0;
      const eyeScale = fb.eyeScale || 1.0;
      const eyeSpread = fb.eyeSpread || 1.0;
      const mouthOffsetY = fb.mouthOffsetY || 0;

      // Cheek blush
      if (p.blush > 0.04) {
        ctx.save();
        ctx.fillStyle = ns.hexToRgba(pal.blush, 0.36 * clamp(p.blush, 0, 1));
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.ellipse(side * r * 0.52, r * 0.22, r * 0.16, r * 0.09, 0, 0, Math.PI * 2);
          ctx.fill();
        }
        ctx.restore();
      }

      const eyeOffsetX = r * 0.34 * eyeSpread;
      const eyeCenterY = -r * 0.07;
      const baseRx = r * 0.215 * eyeScale * (p.eyeScaleX + startleBoost * 0.7);
      const baseRy = r * 0.265 * eyeScale * (p.eyeScaleY + startleBoost);

      for (const side of [-1, 1]) {
        const ex = side * eyeOffsetX;
        const isWink = frame.winkSide === side;
        const squint = side < 0 ? p.leftSquint : p.rightSquint;

        if (!frame.isStartled && p.eyeMode === "closed-sleep") {
          this._drawSleepingEye(ctx, ex, eyeCenterY, baseRx, pal, eyeStyle);
        } else if (!frame.isStartled && p.eyeMode === "squeeze") {
          this._drawSqueezedEye(ctx, ex, eyeCenterY, baseRx, side, pal, eyeStyle);
        } else {
          const openness = isWink
            ? 0.07
            : clamp(frame.blinkOpenness * (1 - squint * 0.6), 0.06, 1.15);
          const rx = baseRx;
          const ry = Math.max(1.2, baseRy * openness);
          this._drawSculptedEye(ctx, ex, eyeCenterY, rx, ry, side, pal, eyeStyle, frame);
        }

        // Tired under-eye bags
        if (p.eyeBags > 0.12) {
          ctx.save();
          ctx.strokeStyle = ns.hexToRgba(pal.ink, 0.36 * clamp(p.eyeBags, 0, 1));
          ctx.lineWidth = Math.max(1.2, baseRx * 0.11);
          ctx.lineCap = "round";
          const bagY = eyeCenterY + baseRy * 0.96;
          ctx.beginPath();
          ctx.moveTo(ex - baseRx * 0.78, bagY);
          ctx.quadraticCurveTo(ex, bagY + baseRx * 0.36, ex + baseRx * 0.78, bagY);
          ctx.stroke();
          ctx.restore();
        }
      }

      this._drawBrows(ctx, r, eyeOffsetX, eyeCenterY, baseRy, pal, frame);
      this._drawMouth(ctx, r, pal, eyeStyle, frame, mouthOffsetY);
      if (!frame.optimized) {
        this._drawReactions(ctx, r, pal, frame);
      } else {
        // Keep only cheap crisp indicator (anger vein / zzz) without animated blur/puffs
        if (p.angerVein > 0.2 || p.zzz > 0.25) {
          this._drawReactions(ctx, r, pal, { ...frame, optimized: true });
        }
      }
    }

    _drawSleepingEye(ctx, ex, ey, rx, pal, eyeStyle) {
      const strokeColor = eyeStyle.ledGlow ? pal.sclera : pal.ink;
      ctx.save();
      if (eyeStyle.ledGlow) {
        ctx.shadowColor = pal.sclera;
        ctx.shadowBlur = rx * 0.5;
      }
      ctx.strokeStyle = strokeColor;
      ctx.lineWidth = Math.max(2, rx * 0.19);
      ctx.lineCap = "round";
      const cy = ey + rx * 0.12;
      ctx.beginPath();
      ctx.moveTo(ex - rx * 0.92, cy - rx * 0.08);
      ctx.quadraticCurveTo(ex, cy + rx * 0.42, ex + rx * 0.92, cy - rx * 0.08);
      ctx.stroke();

      // Tiny peaceful lashes
      ctx.lineWidth = Math.max(1.2, rx * 0.11);
      for (const lx of [-0.45, 0, 0.45]) {
        const bx = ex + rx * lx;
        const by = cy + rx * (0.16 - Math.abs(lx) * 0.15);
        ctx.beginPath();
        ctx.moveTo(bx, by);
        ctx.lineTo(bx + lx * rx * 0.15, by + rx * 0.16);
        ctx.stroke();
      }
      ctx.restore();
    }

    _drawSqueezedEye(ctx, ex, ey, rx, side, pal, eyeStyle) {
      // Expressive >  < tight squeeze for frustration
      const strokeColor = eyeStyle.ledGlow ? pal.sclera : pal.ink;
      ctx.save();
      if (eyeStyle.ledGlow) {
        ctx.shadowColor = pal.sclera;
        ctx.shadowBlur = rx * 0.55;
      }
      ctx.strokeStyle = strokeColor;
      ctx.lineWidth = Math.max(2.2, rx * 0.21);
      ctx.lineCap = "round";
      ctx.lineJoin = "round";

      const tipX = ex - side * rx * 0.45;
      const outerX = ex + side * rx * 0.65;
      ctx.beginPath();
      ctx.moveTo(outerX, ey - rx * 0.42);
      ctx.lineTo(tipX, ey);
      ctx.lineTo(outerX, ey + rx * 0.42);
      ctx.stroke();
      ctx.restore();
    }

    /**
     * Builds a sculpted eye aperture directly (no opaque patch over sclera),
     * so 3D gradients, translucent glass, and cyber visors show seamlessly.
     */
    _traceSculptedEyePath(ctx, ex, ey, rx, ry, side, upperCover, lowerCover, lidAngle) {
      const topDrop = clamp(upperCover, 0, 0.74) * ry * 1.42;
      const botLift = clamp(lowerCover, 0, 0.5) * ry * 1.12;
      // Positive lidAngle = angry (\ /): inner edge drops, outer edge rises
      const tilt = -Math.sin(lidAngle) * rx * 0.52 * side;

      const leftX = ex - rx;
      const rightX = ex + rx;
      const topBaseY = ey - ry * 0.22 + topDrop * 0.52;
      const topLeftY = topBaseY - tilt;
      const topRightY = topBaseY + tilt;
      const topCtrlY = ey - ry * 1.3 + topDrop * 1.52;

      const botCtrlY = ey + ry * 1.3 - botLift * 1.7;
      const botEdgeY = ey + ry * 0.18 - botLift * 0.32;
      const safeTopLeftY = Math.min(botEdgeY - ry * 0.18, topLeftY);
      const safeTopRightY = Math.min(botEdgeY - ry * 0.18, topRightY);
      const midBotY = Math.max(topBaseY + ry * 0.24, botCtrlY * 0.76 + ey * 0.24);

      // Pure smooth ellipse when lids are relaxed (Calm, Surprised, Love, etc.)
      if (upperCover < 0.05 && lowerCover < 0.08) {
        ctx.beginPath();
        ctx.ellipse(ex, ey, rx, ry, 0, 0, Math.PI * 2);
        return {
          isPureEllipse: true,
          leftX,
          rightX,
          topLeftY: safeTopLeftY,
          topRightY: safeTopRightY,
          topCtrlY,
          topDrop,
          botLift,
        };
      }

      ctx.beginPath();
      ctx.moveTo(leftX, safeTopLeftY);
      ctx.quadraticCurveTo(ex, topCtrlY, rightX, safeTopRightY);
      ctx.bezierCurveTo(
        rightX,
        Math.max(safeTopRightY + ry * 0.1, midBotY),
        ex + rx * 0.45,
        midBotY,
        ex,
        midBotY
      );
      ctx.bezierCurveTo(
        ex - rx * 0.45,
        midBotY,
        leftX,
        Math.max(safeTopLeftY + ry * 0.1, midBotY),
        leftX,
        safeTopLeftY
      );
      ctx.closePath();

      return {
        isPureEllipse: false,
        leftX,
        rightX,
        topLeftY: safeTopLeftY,
        topRightY: safeTopRightY,
        topCtrlY,
        topDrop,
        botLift,
      };
    }

    _drawSculptedEye(ctx, ex, ey, rx, ry, side, pal, eyeStyle, frame) {
      const p = this.pose;
      const useSclera = eyeStyle.useSclera !== false;
      const ledGlow = Boolean(eyeStyle.ledGlow);

      // Blink lash arc when nearly shut
      if (ry <= rx * 0.26) {
        ctx.save();
        ctx.strokeStyle = useSclera ? pal.ink : pal.sclera;
        ctx.lineWidth = Math.max(1.8, rx * 0.19);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(ex - rx * 0.9, ey);
        ctx.quadraticCurveTo(ex, ey + rx * 0.28, ex + rx * 0.9, ey);
        ctx.stroke();
        ctx.restore();
        return;
      }

      ctx.save();
      if (ledGlow) {
        ctx.shadowColor = pal.sclera;
        ctx.shadowBlur = rx * 0.7;
      }

      const upperCover = frame.isStartled ? 0 : p.upperLid;
      const lowerCover = frame.isStartled ? 0 : p.lowerLid;
      const eyeMeta = this._traceSculptedEyePath(
        ctx,
        ex,
        ey,
        rx,
        ry,
        side,
        upperCover,
        lowerCover,
        p.upperLidAngle
      );

      if (useSclera) {
        ctx.fillStyle = pal.sclera;
        ctx.fill();
      } else {
        ctx.fillStyle = ns.hexToRgba(pal.sclera, 0.16);
        ctx.fill();
      }

      // Clip iris & pupil cleanly inside the sculpted aperture
      ctx.save();
      ctx.clip();

      // Keep pupils/hearts/spirals centered inside the visible aperture opening
      const visCenterY = ey + (eyeMeta.topDrop - eyeMeta.botLift) * 0.3;
      const visHalfH = Math.max(ry * 0.38, ry - (eyeMeta.topDrop + eyeMeta.botLift) * 0.42);
      const pupilScaleAdjust = clamp(visHalfH / (ry * 0.85), 0.72, 1.0);
      const pupilR = rx * 0.54 * p.pupilScale * pupilScaleAdjust;
      const maxShiftX = Math.max(0, rx - pupilR * 0.75);
      const maxShiftY = Math.max(0, visHalfH - pupilR * 0.72);
      const px = ex + clamp(this.gazeX.value, -1, 1) * maxShiftX;
      const py = visCenterY + clamp(this.gazeY.value, -1, 1) * maxShiftY;

      if (p.pupilType === "spiral") {
        this._drawSpiralPupil(ctx, px, py, pupilR * 0.9, side, pal, frame.timeSec);
      } else if (p.pupilType === "heart") {
        this._drawHeartPupil(ctx, px, py, pupilR * 0.88, pal, useSclera);
      } else {
        if (useSclera && pal.iris !== pal.pupil) {
          ctx.fillStyle = pal.iris;
          ctx.beginPath();
          ctx.arc(px, py, pupilR * 1.12, 0, Math.PI * 2);
          ctx.fill();
        }

        ctx.fillStyle = useSclera ? pal.pupil : pal.sclera;
        ctx.beginPath();
        ctx.arc(px, py, pupilR * (useSclera ? 0.86 : 0.96), 0, Math.PI * 2);
        ctx.fill();

        const glintR = Math.max(1, pupilR * 0.28);
        ctx.fillStyle = useSclera ? "#FFFFFF" : "rgba(255,255,255,0.85)";
        ctx.beginPath();
        ctx.arc(px - pupilR * 0.28, py - pupilR * 0.28, glintR, 0, Math.PI * 2);
        ctx.fill();

        if (p.pupilType === "sparkle") {
          ctx.beginPath();
          ctx.arc(px + pupilR * 0.28, py + pupilR * 0.26, glintR * 0.58, 0, Math.PI * 2);
          ctx.fill();
        }
      }

      ctx.restore(); // unclip

      // Sclera outline (crisper when skin sets scleraOutline: true for overflowing eyes)
      if (useSclera) {
        const strongBorder = Boolean(eyeStyle.scleraOutline);
        ctx.strokeStyle = strongBorder ? pal.ink : ns.hexToRgba(pal.ink, 0.14);
        ctx.lineWidth = strongBorder ? Math.max(1.4, rx * 0.11) : Math.max(0.8, rx * 0.06);
        ctx.stroke();
      }

      // Trace the exact top contour of the sculpted eye when lid is lowered (> 0.12)
      if (!eyeMeta.isPureEllipse && upperCover > 0.12) {
        ctx.strokeStyle = useSclera ? pal.ink : pal.sclera;
        ctx.lineWidth = Math.max(1.4, rx * 0.13);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(eyeMeta.leftX, eyeMeta.topLeftY);
        ctx.quadraticCurveTo(ex, eyeMeta.topCtrlY, eyeMeta.rightX, eyeMeta.topRightY);
        ctx.stroke();
      }

      ctx.restore();
    }

    _drawSpiralPupil(ctx, px, py, radius, side, pal, timeSec) {
      ctx.save();
      ctx.translate(px, py);
      ctx.rotate(timeSec * 6.5 * side);
      ctx.strokeStyle = pal.pupil;
      ctx.lineWidth = Math.max(1.4, radius * 0.22);
      ctx.lineCap = "round";
      ctx.beginPath();
      const turns = 2.4;
      const steps = 34;
      for (let i = 0; i <= steps; i++) {
        const t = i / steps;
        const ang = t * Math.PI * 2 * turns;
        const rad = t * radius * 0.95;
        const sx = Math.cos(ang) * rad;
        const sy = Math.sin(ang) * rad;
        if (i === 0) ctx.moveTo(sx, sy);
        else ctx.lineTo(sx, sy);
      }
      ctx.stroke();
      ctx.restore();
    }

    _drawHeartPupil(ctx, px, py, s, pal, useSclera) {
      ctx.save();
      ctx.translate(px, py + s * 0.1);
      ctx.fillStyle = useSclera ? "#E11D48" : pal.sclera;
      ctx.beginPath();
      ctx.moveTo(0, s * 0.65);
      ctx.bezierCurveTo(-s * 1.15, -s * 0.05, -s * 0.6, -s * 0.95, 0, -s * 0.3);
      ctx.bezierCurveTo(s * 0.6, -s * 0.95, s * 1.15, -s * 0.05, 0, s * 0.65);
      ctx.fill();

      ctx.fillStyle = "rgba(255,255,255,0.85)";
      ctx.beginPath();
      ctx.arc(-s * 0.35, -s * 0.35, s * 0.16, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }

    _drawBrows(ctx, r, eyeOffsetX, eyeCenterY, baseRy, pal, frame) {
      const p = this.pose;
      ctx.save();
      ctx.strokeStyle = pal.brow;
      ctx.lineWidth = Math.max(1.8, r * 0.088);
      ctx.lineCap = "round";

      for (const side of [-1, 1]) {
        const bx = side * eyeOffsetX;
        const asym = side < 0 ? p.browLeftOffset : p.browRightOffset;
        const by =
          eyeCenterY -
          baseRy -
          r * 0.14 +
          (p.browY + asym + frame.scrollBrowLift) * r * 0.15;

        const halfW = r * 0.19;
        const tiltY = side * p.browTilt * r * 0.1;
        const arch = -p.browCurve * r * 0.09;

        ctx.beginPath();
        ctx.moveTo(bx - halfW, by + tiltY);
        ctx.quadraticCurveTo(bx, by + arch, bx + halfW, by - tiltY);
        ctx.stroke();
      }
      ctx.restore();
    }

    _drawMouth(ctx, r, pal, eyeStyle, frame, mouthOffsetY = 0) {
      const p = this.pose;
      const ledGlow = Boolean(eyeStyle.ledGlow);
      const strokeColor = ledGlow ? pal.sclera : pal.ink;

      const mx = p.mouthShiftX * r * 0.14;
      const my = r * (0.4 + mouthOffsetY) + (frame.isStartled ? r * 0.04 : 0);
      const hw = r * 0.26 * p.mouthWidth;
      const strokeW = Math.max(1.8, r * 0.095);

      ctx.save();
      if (ledGlow) {
        ctx.shadowColor = pal.sclera;
        ctx.shadowBlur = r * 0.18;
      }
      ctx.strokeStyle = strokeColor;
      ctx.lineWidth = strokeW;
      ctx.lineCap = "round";
      ctx.lineJoin = "round";

      if (p.mouthType === "o" || p.mouthType === "yawn" || (frame.isStartled && p.mouthOpen > 0.2)) {
        const yawnPulse = p.mouthType === "yawn" ? 0.8 + 0.25 * Math.sin(frame.timeSec * 2.1) : 1;
        const rx = Math.max(r * 0.055, hw * 0.72);
        const ry = Math.max(
          r * 0.06,
          r * 0.145 * (p.mouthOpen + (frame.isStartled ? 0.35 : 0)) * yawnPulse
        );
        ctx.fillStyle = ledGlow ? ns.hexToRgba(pal.sclera, 0.28) : pal.ink;
        ctx.beginPath();
        ctx.ellipse(mx, my, rx, ry, 0, 0, Math.PI * 2);
        ctx.fill();
        if (ledGlow) ctx.stroke();
      } else if (p.mouthType === "teeth") {
        // Clean rounded clenched-teeth pill (angry / frustrated)
        const boxH = r * (0.16 + p.mouthOpen * 0.14);
        const topY = my - boxH * 0.48;
        const rad = boxH * 0.45;
        ctx.beginPath();
        ctx.moveTo(mx - hw + rad, topY);
        ctx.lineTo(mx + hw - rad, topY);
        ctx.quadraticCurveTo(mx + hw, topY, mx + hw, topY + boxH * 0.5);
        ctx.quadraticCurveTo(mx + hw, topY + boxH, mx + hw - rad, topY + boxH);
        ctx.lineTo(mx - hw + rad, topY + boxH);
        ctx.quadraticCurveTo(mx - hw, topY + boxH, mx - hw, topY + boxH * 0.5);
        ctx.quadraticCurveTo(mx - hw, topY, mx - hw + rad, topY);
        ctx.closePath();

        ctx.fillStyle = ledGlow ? ns.hexToRgba(pal.sclera, 0.25) : "#FFFFFF";
        ctx.fill();
        ctx.lineWidth = Math.max(1.4, strokeW * 0.72);
        ctx.stroke();

        // Crisp tooth dividers
        ctx.lineWidth = Math.max(1, r * 0.036);
        for (const tx of [-0.45, 0, 0.45]) {
          ctx.beginPath();
          ctx.moveTo(mx + hw * tx, topY + boxH * 0.1);
          ctx.lineTo(mx + hw * tx, topY + boxH * 0.9);
          ctx.stroke();
        }
      } else if (p.mouthType === "wavy" || p.mouthWobble > 0.35) {
        const amp = r * 0.048 * Math.max(0.4, p.mouthWobble);
        const phase = frame.timeSec * (frame.energy > 1 ? 8 : 3.5);
        ctx.beginPath();
        const segs = 14;
        for (let i = 0; i <= segs; i++) {
          const t = i / segs;
          const x = mx - hw + t * hw * 2;
          const baseArc = Math.sin(t * Math.PI) * (-p.mouthCurve * r * 0.1);
          const wave = Math.sin(t * Math.PI * 3 + phase) * amp;
          const y = my + baseArc + wave;
          if (i === 0) ctx.moveTo(x, y);
          else ctx.lineTo(x, y);
        }
        ctx.stroke();
      } else if (p.mouthType === "grimace") {
        const curveY = -p.mouthCurve * r * 0.18;
        ctx.beginPath();
        ctx.moveTo(mx - hw, my + r * 0.04);
        ctx.quadraticCurveTo(mx, my + curveY, mx + hw, my + r * 0.04);
        ctx.stroke();
      } else if (p.mouthType === "laugh" || (p.mouthOpen > 0.22 && p.mouthCurve > 0.3)) {
        // Joyful upturned bean-shaped open smile with crisp upper teeth & warm tongue
        const isLaugh = p.mouthType === "laugh";
        const dip = Math.max(r * 0.2, p.mouthCurve * r * (isLaugh ? 0.3 : 0.26));
        const cornerY = my - r * 0.11;
        const topMidY = my - r * 0.04;
        const botY = my + dip * 0.85;

        ctx.beginPath();
        ctx.moveTo(mx - hw, cornerY);
        ctx.quadraticCurveTo(mx, topMidY, mx + hw, cornerY);
        ctx.bezierCurveTo(mx + hw * 1.04, cornerY + dip * 0.65, mx + hw * 0.52, botY, mx, botY);
        ctx.bezierCurveTo(mx - hw * 0.52, botY, mx - hw * 1.04, cornerY + dip * 0.65, mx - hw, cornerY);
        ctx.closePath();

        ctx.fillStyle = ledGlow ? ns.hexToRgba(pal.sclera, 0.25) : "#220F14";
        ctx.fill();

        if (!ledGlow) {
          ctx.save();
          ctx.clip();
          // Crisp curved white upper teeth crescent
          if (isLaugh) {
            ctx.fillStyle = "#FFFFFF";
            ctx.beginPath();
            ctx.moveTo(mx - hw * 1.02, cornerY - r * 0.02);
            ctx.quadraticCurveTo(mx, topMidY + r * 0.1, mx + hw * 1.02, cornerY - r * 0.02);
            ctx.lineTo(mx + hw * 1.02, cornerY - r * 0.14);
            ctx.lineTo(mx - hw * 1.02, cornerY - r * 0.14);
            ctx.closePath();
            ctx.fill();
          }

          // Warm tucked tongue crescent at bottom
          ctx.fillStyle = "#FB7185";
          ctx.beginPath();
          ctx.ellipse(mx, botY + dip * 0.04, hw * 0.52, dip * 0.42, 0, 0, Math.PI * 2);
          ctx.fill();
          ctx.restore();
        }
        ctx.lineWidth = Math.max(1.3, strokeW * 0.52);
        ctx.strokeStyle = ledGlow ? pal.sclera : "#181014";
        ctx.stroke();
      } else {
        const ctrlY = my + p.mouthCurve * r * 0.22;
        const endLift = -p.mouthCurve * r * 0.04;
        ctx.beginPath();
        ctx.moveTo(mx - hw, my + endLift);
        ctx.quadraticCurveTo(mx, ctrlY, mx + hw, my + endLift);
        ctx.stroke();
      }

      ctx.restore();
    }

    _drawReactions(ctx, r, pal, frame) {
      const p = this.pose;
      const t = frame.timeSec;
      const opt = Boolean(frame.optimized);

      // Sweat drop (skipped in cheap optimized mode)
      if (!opt && p.sweatDrop > 0.15) {
        ctx.save();
        const dropBob = (t * 1.6) % 1;
        const sx = r * 0.72;
        const sy = -r * 0.42 + dropBob * r * 0.14;
        const s = r * 0.12 * p.sweatDrop;
        ctx.globalAlpha = clamp(p.sweatDrop * (1 - dropBob * 0.35), 0, 1);
        ctx.fillStyle = pal.accent || "#38BDF8";
        ctx.beginPath();
        ctx.moveTo(sx, sy - s * 1.2);
        ctx.quadraticCurveTo(sx + s * 0.9, sy + s * 0.2, sx, sy + s);
        ctx.quadraticCurveTo(sx - s * 0.9, sy + s * 0.2, sx, sy - s * 1.2);
        ctx.fill();
        ctx.restore();
      }

      // Anger pulsing vein (placed cleanly above right brow with dark high-contrast outline)
      if (p.angerVein > 0.2) {
        ctx.save();
        const pulse = 1 + Math.sin(t * 9) * 0.14;
        ctx.translate(r * 0.66, -r * 0.64);
        ctx.scale(pulse, pulse);
        ctx.strokeStyle = "#7F1D1D";
        ctx.lineWidth = Math.max(1.8, r * 0.065);
        ctx.lineCap = "round";
        const v = r * 0.1;
        for (let i = 0; i < 4; i++) {
          ctx.rotate(Math.PI / 2);
          ctx.beginPath();
          ctx.moveTo(v * 0.35, v * 0.35);
          ctx.quadraticCurveTo(v * 0.45, v * 0.9, v * 0.95, v * 0.95);
          ctx.stroke();
        }
        ctx.restore();
      }

      // Frustration / anger steam puffs (skipped in cheap optimized mode)
      if (!opt && p.steamPuff > 0.2) {
        ctx.save();
        for (const side of [-1, 1]) {
          const cycle = (t * 1.15 + (side > 0 ? 0.45 : 0)) % 1;
          ctx.globalAlpha = Math.sin(cycle * Math.PI) * p.steamPuff * 0.88;
          ctx.fillStyle = "rgba(241, 245, 249, 0.92)";
          const px = side * (r * 1.04 + cycle * r * 0.18);
          const py = -r * 0.54 - cycle * r * 0.38;
          const pr = r * (0.075 + cycle * 0.06);
          ctx.beginPath();
          ctx.arc(px, py, pr, 0, Math.PI * 2);
          ctx.arc(px + side * pr * 0.55, py - pr * 0.45, pr * 0.68, 0, Math.PI * 2);
          ctx.fill();
        }
        ctx.restore();
      }

      // Sparkles (skipped in cheap optimized mode)
      if (!opt && p.sparkles > 0.2) {
        ctx.save();
        ctx.fillStyle = "#FDE047";
        const spots = [
          { x: -r * 0.78, y: -r * 0.55, ph: 0 },
          { x: r * 0.8, y: -r * 0.48, ph: 2.1 },
        ];
        for (const sp of spots) {
          const sc = (0.65 + 0.35 * Math.sin(t * 4.5 + sp.ph)) * r * 0.12 * p.sparkles;
          ctx.beginPath();
          ctx.moveTo(sp.x, sp.y - sc);
          ctx.lineTo(sp.x + sc * 0.28, sp.y - sc * 0.28);
          ctx.lineTo(sp.x + sc, sp.y);
          ctx.lineTo(sp.x + sc * 0.28, sp.y + sc * 0.28);
          ctx.lineTo(sp.x, sp.y + sc);
          ctx.lineTo(sp.x - sc * 0.28, sp.y + sc * 0.28);
          ctx.lineTo(sp.x - sc, sp.y);
          ctx.lineTo(sp.x - sc * 0.28, sp.y - sc * 0.28);
          ctx.closePath();
          ctx.fill();
        }
        ctx.restore();
      }

      // Floating Zzz (sleeping)
      if (p.zzz > 0.25) {
        ctx.save();
        ctx.fillStyle = pal.ink;
        ctx.font = `800 ${Math.max(9, Math.round(r * 0.24))}px system-ui, sans-serif`;
        ctx.textAlign = "center";
        for (let i = 0; i < 3; i++) {
          const cycle = (t * 0.48 + i * 0.33) % 1;
          ctx.globalAlpha = Math.sin(cycle * Math.PI) * p.zzz * 0.9;
          ctx.fillText(
            i === 0 ? "Z" : "z",
            r * 0.66 + cycle * r * 0.26,
            -r * 0.32 - cycle * r * 0.65
          );
        }
        ctx.restore();
      }
    }

    _drawRigGuides(ctx, r, fb) {
      ctx.save();
      ctx.strokeStyle = "rgba(56, 189, 248, 0.55)";
      ctx.setLineDash([3, 3]);
      ctx.lineWidth = 1;

      ctx.beginPath();
      ctx.arc(0, 0, r, 0, Math.PI * 2);
      ctx.stroke();

      const fx = fb.x * r;
      const fy = fb.y * r;
      const gx = fx + this.gazeX.value * r * 0.35;
      const gy = fy + this.gazeY.value * r * 0.35;
      ctx.setLineDash([]);
      ctx.strokeStyle = "#10B981";
      ctx.beginPath();
      ctx.moveTo(fx, fy);
      ctx.lineTo(gx, gy);
      ctx.stroke();

      ctx.fillStyle = "#10B981";
      ctx.beginPath();
      ctx.arc(gx, gy, 3.5, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }

    start() {
      if (this._rafId) return;
      this._lastNow = performance.now();
      const loop = (now) => {
        const frame = this.step(now);
        this.renderFrame(frame);
        this._rafId = requestAnimationFrame(loop);
      };
      this._rafId = requestAnimationFrame(loop);
    }

    stop() {
      if (this._rafId) {
        cancelAnimationFrame(this._rafId);
        this._rafId = null;
      }
    }
  }

  ns.DEFAULT_TUNING = DEFAULT_TUNING;
  ns.WatcherRigInstance = WatcherRigInstance;
})(window);
