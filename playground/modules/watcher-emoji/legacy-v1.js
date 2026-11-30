/**
 * v01 · Legacy WatcherEmoji (Faithful port of app/src/main/.../WatcherEmoji.kt & WatcherEmojiView.kt)
 * Preserved in the playground so we can inspect and compare the original design side-by-side
 * with the new skinnable live-rig designs.
 */
(function (root) {
  const ns = (root.ReelPlayground = root.ReelPlayground || {});

  const LEGACY_COLORS = {
    0: "#FACC15",
    1: "#FBBF24",
    2: "#F87171",
  };
  const DARK_INK = "#111318";

  function decelerate(t) {
    return 1 - (1 - t) * (1 - t);
  }

  class LegacyWatcherInstance {
    constructor(canvas) {
      this.canvas = canvas;
      this.ctx = canvas.getContext("2d");
      this.statusLevel = 0; // 0 = calm, 1 = 75%+, 2 = over limit
      this.lookX = 0.15;
      this.lookY = 0.28;
      this.blinkOpenness = 1;
      this.headLift = 0;

      this._scrollActive = false;
      this._scrollStart = 0;
      this._scrollDuration = 440;

      this._blinkActive = false;
      this._blinkStart = 0;
      this._nextBlinkAt = performance.now() + 2600;
      this._rafId = null;
      this._lastTick = performance.now();
    }

    setStatusLevel(level) {
      this.statusLevel = Math.max(0, Math.min(2, level | 0));
    }

    triggerScrollWatch() {
      this._scrollActive = true;
      this._scrollStart = performance.now();
    }

    triggerBlink() {
      this._blinkActive = true;
      this._blinkStart = performance.now();
    }

    step(now) {
      // Scroll animation (exact 440ms curve from WatcherEmoji.kt / WatcherEmojiView.kt)
      if (this._scrollActive) {
        const rawT = (now - this._scrollStart) / this._scrollDuration;
        if (rawT >= 1) {
          this._scrollActive = false;
          this.lookX = 0.15;
          this.lookY = 0.28;
          this.headLift = 0;
        } else {
          const t = decelerate(Math.max(0, Math.min(1, rawT)));
          if (t < 0.45) {
            const p = t / 0.45;
            this.lookY = 0.30 - 1.0 * p;
            this.lookX = 0.15 * (1 - p);
            this.headLift = Math.sin(p * Math.PI);
          } else if (t < 0.72) {
            const p = (t - 0.45) / 0.27;
            this.lookY = -0.70 + 0.20 * p;
            this.lookX = 0.08 * p;
            this.headLift = 0.3 * (1 - p);
          } else {
            const p = (t - 0.72) / 0.28;
            this.lookY = -0.50 + 0.78 * p;
            this.lookX = 0.08 + 0.07 * p;
            this.headLift = 0;
          }
        }
      }

      // Autonomous 4.2s blink
      if (!this._blinkActive && now >= this._nextBlinkAt) {
        this._blinkActive = true;
        this._blinkStart = now;
        this._nextBlinkAt = now + 4200;
      }

      if (this._blinkActive) {
        const bt = (now - this._blinkStart) / 155;
        if (bt >= 1) {
          this._blinkActive = false;
          this.blinkOpenness = 1;
        } else if (bt < 0.45) {
          const p = bt / 0.45;
          this.blinkOpenness = 1 - 0.92 * p;
        } else {
          const p = (bt - 0.45) / 0.55;
          this.blinkOpenness = 0.08 + 0.92 * p;
        }
      }
    }

    render() {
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

      const cx = cssW / 2;
      const cy = cssH / 2 - this.headLift * minDim * 0.06;
      const r = minDim * 0.44;

      // Face circle
      ctx.fillStyle = LEGACY_COLORS[this.statusLevel] || LEGACY_COLORS[0];
      ctx.beginPath();
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.fill();

      // Eyes & pupils
      const blink = this.blinkOpenness;
      const eyeOffsetX = r * 0.34;
      const eyeCenterY = cy - r * 0.08;
      const eyeRx = r * 0.22;
      const eyeRy = Math.max(0.5, r * 0.27 * blink);
      const pupilR = r * 0.13;

      const maxShiftX = Math.max(0, eyeRx - pupilR * 0.7);
      const maxShiftY = Math.max(0, eyeRy - pupilR * 0.55);
      const pxShift = Math.max(-1, Math.min(1, this.lookX)) * maxShiftX;
      const pyShift = Math.max(-1, Math.min(1, this.lookY)) * maxShiftY;

      for (const side of [-1, 1]) {
        const ex = cx + side * eyeOffsetX;
        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath();
        ctx.ellipse(ex, eyeCenterY, eyeRx, eyeRy, 0, 0, Math.PI * 2);
        ctx.fill();

        if (blink > 0.25) {
          ctx.fillStyle = DARK_INK;
          ctx.beginPath();
          ctx.arc(
            ex + pxShift,
            eyeCenterY + pyShift,
            pupilR * Math.min(1, blink),
            0,
            Math.PI * 2
          );
          ctx.fill();
        }
      }

      // Reactive mouth expression
      const strokeW = Math.max(1.5, r * 0.1);
      const mouthY = cy + r * 0.4;
      const mouthHalfW = r * 0.28;
      ctx.strokeStyle = DARK_INK;
      ctx.lineWidth = strokeW;
      ctx.lineCap = "round";
      ctx.beginPath();

      if (this.statusLevel === 0) {
        // Smile arc (15deg -> 165deg)
        const boxW = mouthHalfW * 2;
        const boxH = r * 0.24;
        const acx = cx;
        const acy = mouthY - r * 0.1 + boxH / 2;
        ctx.ellipse(
          acx,
          acy,
          boxW / 2,
          boxH / 2,
          0,
          (15 * Math.PI) / 180,
          (165 * Math.PI) / 180
        );
      } else if (this.statusLevel === 1) {
        ctx.moveTo(cx - mouthHalfW, mouthY);
        ctx.lineTo(cx + mouthHalfW, mouthY);
      } else {
        // Frown arc (200deg -> 340deg)
        const boxW = mouthHalfW * 2;
        const boxH = r * 0.26;
        const acx = cx;
        const acy = mouthY - r * 0.04 + boxH / 2;
        ctx.ellipse(
          acx,
          acy,
          boxW / 2,
          boxH / 2,
          0,
          (200 * Math.PI) / 180,
          (340 * Math.PI) / 180
        );
      }
      ctx.stroke();

      ctx.restore();
    }

    start() {
      if (this._rafId) return;
      const loop = (now) => {
        this.step(now);
        this.render();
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

  ns.LegacyWatcherInstance = LegacyWatcherInstance;
})(window);
