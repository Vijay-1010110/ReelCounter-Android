/**
 * Pluggable Outer Skin System
 * Skins ONLY define the outer vessel, material tokens, and optional post-face sheen.
 * All eye tracking, blinks, eyelids, brows, mouth shapes, and particles are handled
 * once by the Universal Face Rig (rig-engine.js).
 */
(function (root) {
  const ns = (root.ReelPlayground = root.ReelPlayground || {});

  function hexToRgba(hex, alpha) {
    const clean = hex.replace("#", "");
    const full =
      clean.length === 3
        ? clean
            .split("")
            .map((c) => c + c)
            .join("")
        : clean;
    const num = parseInt(full, 16);
    const r = (num >> 16) & 255;
    const g = (num >> 8) & 255;
    const b = num & 255;
    return `rgba(${r}, ${g}, ${b}, ${alpha})`;
  }

  function roundedRectPath(ctx, x, y, w, h, r) {
    const radius = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + radius, y);
    ctx.lineTo(x + w - radius, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + radius);
    ctx.lineTo(x + w, y + h - radius);
    ctx.quadraticCurveTo(x + w, y + h, x + w - radius, y + h);
    ctx.lineTo(x + radius, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - radius);
    ctx.lineTo(x, y + radius);
    ctx.quadraticCurveTo(x, y, x + radius, y);
    ctx.closePath();
  }

  function roundedPolygonPath(ctx, pts, cornerRatio = 0.25) {
    const n = pts.length;
    ctx.beginPath();
    for (let i = 0; i < n; i++) {
      const prev = pts[(i - 1 + n) % n];
      const curr = pts[i];
      const next = pts[(i + 1) % n];
      const p1x = curr[0] + (prev[0] - curr[0]) * cornerRatio;
      const p1y = curr[1] + (prev[1] - curr[1]) * cornerRatio;
      const p2x = curr[0] + (next[0] - curr[0]) * cornerRatio;
      const p2y = curr[1] + (next[1] - curr[1]) * cornerRatio;
      if (i === 0) ctx.moveTo(p1x, p1y);
      else ctx.lineTo(p1x, p1y);
      ctx.quadraticCurveTo(curr[0], curr[1], p2x, p2y);
    }
    ctx.closePath();
  }

  const AVATAR_OPTIONS = {
    skinTones: {
      porcelain: { id: "porcelain", label: "Porcelain", base: "#FFE9DA", shadow: "#F4C9B0", cheek: "#FB7185" },
      light: { id: "light", label: "Light", base: "#FFE0C8", shadow: "#F0BC99", cheek: "#FB7185" },
      warm: { id: "warm", label: "Warm", base: "#F6C8A0", shadow: "#DC9F6E", cheek: "#F472B6" },
      olive: { id: "olive", label: "Olive", base: "#E3B887", shadow: "#C29460", cheek: "#E11D48" },
      golden: { id: "golden", label: "Golden", base: "#DCA26E", shadow: "#BA7E48", cheek: "#E11D48" },
      caramel: { id: "caramel", label: "Caramel", base: "#AC7248", shadow: "#88522D", cheek: "#E11D48" },
      deep: { id: "deep", label: "Deep", base: "#73462C", shadow: "#522D18", cheek: "#FB7185" },
    },
    hairColors: {
      charcoal: { id: "charcoal", label: "Black", base: "#1D2028", hi: "#343947" },
      chestnut: { id: "chestnut", label: "Brown", base: "#5E3724", hi: "#7E4B33" },
      auburn: { id: "auburn", label: "Auburn", base: "#9E3C1E", hi: "#C0502D" },
      blonde: { id: "blonde", label: "Blonde", base: "#D8A33E", hi: "#EEBE61" },
      silver: { id: "silver", label: "Silver", base: "#CBD5E1", hi: "#F1F5F9" },
      indigo: { id: "indigo", label: "Indigo", base: "#3B429F", hi: "#5B64CA" },
      rose: { id: "rose", label: "Rose", base: "#DB2777", hi: "#F472B6" },
    },
    faceShapes: {
      round: { id: "round", label: "Round" },
      oval: { id: "oval", label: "Oval" },
      square: { id: "square", label: "Square Jaw" },
      heart: { id: "heart", label: "Heart Chin" },
      diamond: { id: "diamond", label: "Diamond" },
      chubby: { id: "chubby", label: "Chubby" },
    },
    faceFeatures: {
      none: { id: "none", label: "Clean" },
      freckles: { id: "freckles", label: "Freckles" },
      "round-glasses": { id: "round-glasses", label: "Round Glasses" },
      "square-glasses": { id: "square-glasses", label: "Square Glasses" },
      headband: { id: "headband", label: "Headband" },
    },
    boyHairs: {
      spiky: { id: "spiky", label: "Spiky Crop" },
      "side-part": { id: "side-part", label: "Side Part" },
      quiff: { id: "quiff", label: "Quiff" },
      curtains: { id: "curtains", label: "Wavy Curtain" },
      curly: { id: "curly", label: "Curly Puff" },
      fringe: { id: "fringe", label: "Messy Fringe" },
      buzz: { id: "buzz", label: "Clean Buzz" },
      beanie: { id: "beanie", label: "Knit Beanie" },
    },
    girlHairs: {
      bob: { id: "bob", label: "Sleek Bob" },
      ponytail: { id: "ponytail", label: "High Ponytail" },
      buns: { id: "buns", label: "Space Buns" },
      pigtails: { id: "pigtails", label: "Twin Pigtails" },
      braid: { id: "braid", label: "Side Braid" },
      "long-wavy": { id: "long-wavy", label: "Long Wavy" },
      pixie: { id: "pixie", label: "Pixie Cut" },
      "curly-halo": { id: "curly-halo", label: "Curly Halo" },
    },
  };

  function traceFaceStructure(ctx, cx, cy, r, shapeId) {
    ctx.beginPath();
    if (shapeId === "oval") {
      ctx.ellipse(cx, cy + r * 0.04, r * 0.78, r * 0.89, 0, 0, Math.PI * 2);
    } else if (shapeId === "chubby") {
      // Plump full cheeks + soft wide chin
      ctx.moveTo(cx, cy - r * 0.8);
      ctx.bezierCurveTo(cx + r * 0.78, cy - r * 0.8, cx + r * 0.96, cy - r * 0.02, cx + r * 0.9, cy + r * 0.44);
      ctx.quadraticCurveTo(cx + r * 0.75, cy + r * 0.88, cx, cy + r * 0.88);
      ctx.quadraticCurveTo(cx - r * 0.75, cy + r * 0.88, cx - r * 0.9, cy + r * 0.44);
      ctx.bezierCurveTo(cx - r * 0.96, cy - r * 0.02, cx - r * 0.78, cy - r * 0.8, cx, cy - r * 0.8);
    } else if (shapeId === "diamond") {
      // Narrower brow & chin, crisp prominent cheekbones
      ctx.moveTo(cx, cy - r * 0.86);
      ctx.quadraticCurveTo(cx + r * 0.56, cy - r * 0.8, cx + r * 0.86, cy + r * 0.02);
      ctx.quadraticCurveTo(cx + r * 0.56, cy + r * 0.74, cx, cy + r * 0.92);
      ctx.quadraticCurveTo(cx - r * 0.56, cy + r * 0.74, cx - r * 0.86, cy + r * 0.02);
      ctx.quadraticCurveTo(cx - r * 0.56, cy - r * 0.8, cx, cy - r * 0.86);
    } else if (shapeId === "square") {
      ctx.moveTo(cx, cy - r * 0.82);
      ctx.bezierCurveTo(
        cx + r * 0.78,
        cy - r * 0.82,
        cx + r * 0.86,
        cy - r * 0.15,
        cx + r * 0.78,
        cy + r * 0.44
      );
      ctx.quadraticCurveTo(cx + r * 0.72, cy + r * 0.86, cx, cy + r * 0.88);
      ctx.quadraticCurveTo(cx - r * 0.72, cy + r * 0.86, cx - r * 0.78, cy + r * 0.44);
      ctx.bezierCurveTo(
        cx - r * 0.86,
        cy - r * 0.15,
        cx - r * 0.78,
        cy - r * 0.82,
        cx,
        cy - r * 0.82
      );
    } else if (shapeId === "heart") {
      ctx.moveTo(cx, cy - r * 0.82);
      ctx.bezierCurveTo(
        cx + r * 0.88,
        cy - r * 0.8,
        cx + r * 0.88,
        cy + r * 0.05,
        cx + r * 0.56,
        cy + r * 0.54
      );
      ctx.quadraticCurveTo(cx + r * 0.25, cy + r * 0.9, cx, cy + r * 0.92);
      ctx.quadraticCurveTo(cx - r * 0.25, cy + r * 0.9, cx - r * 0.56, cy + r * 0.54);
      ctx.bezierCurveTo(
        cx - r * 0.88,
        cy + r * 0.05,
        cx - r * 0.88,
        cy - r * 0.8,
        cx,
        cy - r * 0.82
      );
    } else {
      ctx.ellipse(cx, cy + r * 0.04, r * 0.84, r * 0.84, 0, 0, Math.PI * 2);
    }
    ctx.closePath();
  }

  function resolveAvatarStyle(state, isGirl) {
    const av = state.avatar || {};
    const tone = AVATAR_OPTIONS.skinTones[av.skinTone] || AVATAR_OPTIONS.skinTones[isGirl ? "light" : "warm"];
    const hair = AVATAR_OPTIONS.hairColors[av.hairColor] || AVATAR_OPTIONS.hairColors[isGirl ? "chestnut" : "charcoal"];
    const shape = av.faceShape || (isGirl ? "heart" : "square");
    const hairStyle = isGirl ? av.girlHair || "bob" : av.boyHair || "spiky";
    const feature = av.faceFeature || "none";
    return { tone, hair, shape, hairStyle, feature };
  }

  function drawHumanShell(ctx, g, state, pal, isGirl) {
    const { cx, cy, r } = g;
    const { tone, hair, shape, hairStyle } = resolveAvatarStyle(state, isGirl);
    const tierColor = state.statusTier === 2 ? "#EF4444" : state.statusTier === 1 ? "#F59E0B" : "#10B981";
    const strokeW = Math.max(1.5, r * 0.042);

    // 1. Back hair layer (behind ears & face)
    ctx.save();
    ctx.fillStyle = hair.base;
    ctx.strokeStyle = "#111318";
    ctx.lineWidth = strokeW;

    if (isGirl) {
      if (hairStyle === "long-wavy") {
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.94, cy - r * 0.2);
        ctx.bezierCurveTo(cx - r * 1.12, cy + r * 0.4, cx - r * 1.05, cy + r * 1.04, cx - r * 0.62, cy + r * 1.06);
        ctx.lineTo(cx + r * 0.62, cy + r * 1.06);
        ctx.bezierCurveTo(cx + r * 1.05, cy + r * 1.04, cx + r * 1.12, cy + r * 0.4, cx + r * 0.94, cy - r * 0.2);
        ctx.arc(cx, cy - r * 0.16, r * 0.94, 0, Math.PI, true);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "bob") {
        ctx.beginPath();
        ctx.arc(cx, cy - r * 0.14, r * 0.96, Math.PI * 0.86, Math.PI * 0.14, false);
        ctx.quadraticCurveTo(cx + r * 1.02, cy + r * 0.68, cx + r * 0.72, cy + r * 0.8);
        ctx.lineTo(cx - r * 0.72, cy + r * 0.8);
        ctx.quadraticCurveTo(cx - r * 1.02, cy + r * 0.68, cx - r * 0.96, cy - r * 0.14);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "ponytail") {
        ctx.beginPath();
        ctx.moveTo(cx + r * 0.46, cy - r * 0.76);
        ctx.bezierCurveTo(cx + r * 1.24, cy - r * 0.92, cx + r * 1.28, cy - r * 0.02, cx + r * 0.88, cy + r * 0.34);
        ctx.quadraticCurveTo(cx + r * 0.72, cy + r * 0.05, cx + r * 0.66, cy - r * 0.45);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
        ctx.fillStyle = tierColor;
        ctx.beginPath();
        ctx.ellipse(cx + r * 0.56, cy - r * 0.66, r * 0.13, r * 0.09, -0.5, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "buns") {
        for (const side of [-1, 1]) {
          ctx.fillStyle = hair.base;
          ctx.beginPath();
          ctx.arc(cx + side * r * 0.68, cy - r * 0.78, r * 0.3, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
          ctx.fillStyle = tierColor;
          ctx.beginPath();
          ctx.arc(cx + side * r * 0.68, cy - r * 0.78, r * 0.1, 0, Math.PI * 2);
          ctx.fill();
        }
      } else if (hairStyle === "pigtails") {
        for (const side of [-1, 1]) {
          ctx.fillStyle = hair.base;
          ctx.beginPath();
          ctx.moveTo(cx + side * r * 0.78, cy - r * 0.1);
          ctx.bezierCurveTo(
            cx + side * r * 1.24,
            cy + r * 0.05,
            cx + side * r * 1.22,
            cy + r * 0.75,
            cx + side * r * 0.86,
            cy + r * 0.92
          );
          ctx.quadraticCurveTo(cx + side * r * 0.68, cy + r * 0.58, cx + side * r * 0.72, cy + r * 0.12);
          ctx.closePath();
          ctx.fill();
          ctx.stroke();
          // Hair tie
          ctx.fillStyle = tierColor;
          ctx.beginPath();
          ctx.arc(cx + side * r * 0.82, cy - r * 0.05, r * 0.1, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }
      } else if (hairStyle === "braid") {
        // Cascading segmented braid over right shoulder
        const links = [
          [0.72, 0.08, 0.18],
          [0.82, 0.34, 0.17],
          [0.86, 0.58, 0.15],
          [0.82, 0.8, 0.13],
        ];
        for (const [bx, by, br] of links) {
          ctx.fillStyle = hair.base;
          ctx.beginPath();
          ctx.arc(cx + r * bx, cy + r * by, r * br, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }
        ctx.fillStyle = tierColor;
        ctx.beginPath();
        ctx.ellipse(cx + r * 0.78, cy + r * 0.94, r * 0.1, r * 0.06, 0.2, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "curly-halo") {
        const puffs = 11;
        for (let i = 0; i < puffs; i++) {
          const ang = Math.PI * 0.95 + (i / (puffs - 1)) * Math.PI * 1.1;
          const px = cx + Math.cos(ang) * r * 0.92;
          const py = cy - r * 0.05 + Math.sin(ang) * r * 0.92;
          ctx.beginPath();
          ctx.arc(px, py, r * 0.3, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }
      }
    } else if (hairStyle === "curly") {
      for (let i = 0; i < 7; i++) {
        const ang = Math.PI * 1.08 + (i / 6) * Math.PI * 0.84;
        ctx.beginPath();
        ctx.arc(cx + Math.cos(ang) * r * 0.82, cy - r * 0.12 + Math.sin(ang) * r * 0.84, r * 0.26, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      }
    }
    ctx.restore();

    // 2. Semantic collar / shirt hint at bottom
    ctx.save();
    ctx.fillStyle = tierColor;
    ctx.strokeStyle = "#111318";
    ctx.lineWidth = strokeW;
    ctx.beginPath();
    ctx.ellipse(cx, cy + r * 0.94, r * 0.48, r * 0.22, 0, Math.PI, 0, false);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();
    ctx.restore();

    // 3. Ears
    const earW = shape === "chubby" ? r * 0.88 : shape === "square" ? r * 0.84 : r * 0.82;
    for (const side of [-1, 1]) {
      ctx.fillStyle = tone.shadow;
      ctx.strokeStyle = "#111318";
      ctx.lineWidth = strokeW * 0.85;
      ctx.beginPath();
      ctx.ellipse(cx + side * earW, cy + r * 0.06, r * 0.13, r * 0.18, side * 0.12, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
    }

    // 4. Head shape with chosen skin tone + subtle cel shadow
    ctx.save();
    traceFaceStructure(ctx, cx, cy, r, shape);
    ctx.fillStyle = tone.base;
    ctx.fill();

    ctx.save();
    ctx.clip();
    ctx.fillStyle = tone.shadow;
    ctx.globalAlpha = 0.42;
    ctx.beginPath();
    ctx.ellipse(cx, cy + r * 0.92, r * 0.95, r * 0.32, 0, 0, Math.PI * 2);
    ctx.fill();

    if (state.statusTier === 2) {
      ctx.fillStyle = "#EF4444";
      ctx.globalAlpha = 0.22;
      ctx.fillRect(cx - r, cy - r, r * 2, r * 2);
    }
    ctx.restore();

    ctx.strokeStyle = "#111318";
    ctx.lineWidth = strokeW;
    traceFaceStructure(ctx, cx, cy, r, shape);
    ctx.stroke();
    ctx.restore();
  }

  function drawHumanHairFront(ctx, g, state, pal, isGirl) {
    const { cx, cy, r } = g;
    const { tone, hair, hairStyle, feature } = resolveAvatarStyle(state, isGirl);
    const tierColor = state.statusTier === 2 ? "#EF4444" : state.statusTier === 1 ? "#F59E0B" : "#10B981";
    const strokeW = Math.max(1.5, r * 0.042);

    // Optional face features (freckles, glasses, headband)
    if (feature === "freckles") {
      ctx.save();
      ctx.fillStyle = tone.shadow;
      ctx.globalAlpha = 0.85;
      const dots = [
        [-0.46, 0.2],
        [-0.36, 0.24],
        [-0.41, 0.28],
        [0.46, 0.2],
        [0.36, 0.24],
        [0.41, 0.28],
      ];
      for (const [dx, dy] of dots) {
        ctx.beginPath();
        ctx.arc(cx + dx * r, cy + dy * r, Math.max(1.2, r * 0.028), 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.restore();
    } else if (feature === "round-glasses" || feature === "square-glasses") {
      ctx.save();
      ctx.strokeStyle = "#111318";
      ctx.lineWidth = Math.max(1.8, r * 0.055);
      const ey = cy + r * 0.02;
      const exOff = r * 0.28;
      if (feature === "round-glasses") {
        const gr = r * 0.23;
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.arc(cx + side * exOff, ey, gr, 0, Math.PI * 2);
          ctx.stroke();
        }
        ctx.beginPath();
        ctx.moveTo(cx - exOff + gr, ey);
        ctx.quadraticCurveTo(cx, ey - r * 0.05, cx + exOff - gr, ey);
        ctx.stroke();
      } else {
        const gw = r * 0.44;
        const gh = r * 0.36;
        for (const side of [-1, 1]) {
          roundedRectPath(ctx, cx + side * exOff - gw / 2, ey - gh / 2, gw, gh, r * 0.09);
          ctx.stroke();
        }
        ctx.beginPath();
        ctx.moveTo(cx - exOff + gw / 2, ey - r * 0.03);
        ctx.lineTo(cx + exOff - gw / 2, ey - r * 0.03);
        ctx.stroke();
      }
      ctx.restore();
    }

    ctx.save();
    ctx.fillStyle = hair.base;
    ctx.strokeStyle = "#111318";
    ctx.lineWidth = strokeW;
    ctx.lineJoin = "round";

    if (!isGirl) {
      if (hairStyle === "beanie") {
        ctx.fillStyle = tierColor;
        ctx.beginPath();
        ctx.arc(cx, cy - r * 0.44, r * 0.84, Math.PI, 0, false);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
        ctx.beginPath();
        ctx.arc(cx, cy - r * 1.24, r * 0.14, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
        ctx.fillStyle = "#1E293B";
        roundedRectPath(ctx, cx - r * 0.86, cy - r * 0.62, r * 1.72, r * 0.22, r * 0.1);
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "buzz") {
        // Ultra-clean short buzz/fade hugging the top crown well above brows
        ctx.beginPath();
        ctx.arc(cx, cy - r * 0.06, r * 0.84, Math.PI * 1.12, Math.PI * -0.12, false);
        ctx.quadraticCurveTo(cx + r * 0.48, cy - r * 0.64, cx, cy - r * 0.64);
        ctx.quadraticCurveTo(cx - r * 0.48, cy - r * 0.64, cx - r * 0.78, cy - r * 0.36);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "quiff") {
        // Swept tall pompadour/quiff silhouette
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.82, cy - r * 0.22);
        ctx.bezierCurveTo(cx - r * 0.9, cy - r * 0.88, cx - r * 0.35, cy - r * 1.18, cx + r * 0.32, cy - r * 1.12);
        ctx.bezierCurveTo(cx + r * 0.88, cy - r * 1.06, cx + r * 0.96, cy - r * 0.56, cx + r * 0.82, cy - r * 0.22);
        ctx.quadraticCurveTo(cx + r * 0.48, cy - r * 0.54, cx, cy - r * 0.56);
        ctx.quadraticCurveTo(cx - r * 0.48, cy - r * 0.54, cx - r * 0.82, cy - r * 0.22);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "curtains") {
        // Middle-parted wavy curtain hair framing temples cleanly above brows
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.88, cy - r * 0.04);
        ctx.arc(cx, cy - r * 0.18, r * 0.88, Math.PI, 0, false);
        ctx.lineTo(cx + r * 0.88, cy - r * 0.04);
        ctx.quadraticCurveTo(cx + r * 0.78, cy - r * 0.48, cx + r * 0.08, cy - r * 0.52);
        ctx.lineTo(cx, cy - r * 0.68);
        ctx.lineTo(cx - r * 0.08, cy - r * 0.52);
        ctx.quadraticCurveTo(cx - r * 0.78, cy - r * 0.48, cx - r * 0.88, cy - r * 0.04);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "spiky") {
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.84, cy - r * 0.22);
        ctx.quadraticCurveTo(cx - r * 0.9, cy - r * 0.68, cx - r * 0.62, cy - r * 0.84);
        ctx.lineTo(cx - r * 0.42, cy - r * 1.06);
        ctx.lineTo(cx - r * 0.16, cy - r * 0.88);
        ctx.lineTo(cx + r * 0.06, cy - r * 1.12);
        ctx.lineTo(cx + r * 0.28, cy - r * 0.88);
        ctx.lineTo(cx + r * 0.54, cy - r * 1.02);
        ctx.lineTo(cx + r * 0.66, cy - r * 0.78);
        ctx.quadraticCurveTo(cx + r * 0.9, cy - r * 0.62, cx + r * 0.84, cy - r * 0.22);
        ctx.quadraticCurveTo(cx + r * 0.42, cy - r * 0.56, cx, cy - r * 0.52);
        ctx.quadraticCurveTo(cx - r * 0.42, cy - r * 0.56, cx - r * 0.84, cy - r * 0.22);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "side-part") {
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.84, cy - r * 0.18);
        ctx.bezierCurveTo(cx - r * 0.92, cy - r * 0.95, cx + r * 0.45, cy - r * 1.06, cx + r * 0.82, cy - r * 0.58);
        ctx.quadraticCurveTo(cx + r * 0.92, cy - r * 0.32, cx + r * 0.84, cy - r * 0.18);
        ctx.quadraticCurveTo(cx + r * 0.38, cy - r * 0.54, cx - r * 0.1, cy - r * 0.48);
        ctx.quadraticCurveTo(cx - r * 0.56, cy - r * 0.45, cx - r * 0.84, cy - r * 0.18);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else if (hairStyle === "curly") {
        const curls = [
          [-0.62, -0.58, 0.22],
          [-0.32, -0.74, 0.26],
          [0.02, -0.78, 0.28],
          [0.36, -0.72, 0.25],
          [0.64, -0.56, 0.21],
        ];
        for (const [ox, oy, cr] of curls) {
          ctx.beginPath();
          ctx.arc(cx + r * ox, cy + r * oy, r * cr, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }
      } else {
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.84, cy - r * 0.2);
        ctx.arc(cx, cy - r * 0.22, r * 0.86, Math.PI, 0, false);
        ctx.lineTo(cx + r * 0.84, cy - r * 0.2);
        ctx.lineTo(cx + r * 0.58, cy - r * 0.52);
        ctx.lineTo(cx + r * 0.34, cy - r * 0.42);
        ctx.lineTo(cx + r * 0.12, cy - r * 0.54);
        ctx.lineTo(cx - r * 0.08, cy - r * 0.42);
        ctx.lineTo(cx - r * 0.36, cy - r * 0.54);
        ctx.lineTo(cx - r * 0.6, cy - r * 0.44);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      }
    } else {
      if (hairStyle === "curly-halo") {
        const curls = [
          [-0.58, -0.62, 0.22],
          [-0.28, -0.74, 0.25],
          [0.04, -0.76, 0.25],
          [0.34, -0.72, 0.24],
          [0.62, -0.6, 0.21],
        ];
        for (const [ox, oy, cr] of curls) {
          ctx.beginPath();
          ctx.arc(cx + r * ox, cy + r * oy, r * cr, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }
      } else if (hairStyle === "pixie") {
        // Chic short cropped pixie with asymmetrical side-swept bang
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.82, cy - r * 0.12);
        ctx.bezierCurveTo(cx - r * 0.92, cy - r * 0.88, cx + r * 0.2, cy - r * 1.06, cx + r * 0.78, cy - r * 0.66);
        ctx.quadraticCurveTo(cx + r * 0.9, cy - r * 0.35, cx + r * 0.82, cy - r * 0.12);
        ctx.quadraticCurveTo(cx + r * 0.45, cy - r * 0.56, cx - r * 0.12, cy - r * 0.52);
        ctx.quadraticCurveTo(cx - r * 0.52, cy - r * 0.46, cx - r * 0.82, cy - r * 0.12);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else {
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.84, cy - r * 0.12);
        ctx.arc(cx, cy - r * 0.18, r * 0.86, Math.PI, 0, false);
        ctx.lineTo(cx + r * 0.84, cy - r * 0.12);
        ctx.quadraticCurveTo(cx + r * 0.48, cy - r * 0.52, cx + r * 0.04, cy - r * 0.52);
        ctx.quadraticCurveTo(cx - r * 0.08, cy - r * 0.62, cx - r * 0.14, cy - r * 0.5);
        ctx.quadraticCurveTo(cx - r * 0.52, cy - r * 0.5, cx - r * 0.84, cy - r * 0.12);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      }
    }

    // Sporty headband over hair crown
    if (feature === "headband" && hairStyle !== "beanie") {
      ctx.strokeStyle = tierColor;
      ctx.lineWidth = Math.max(3, r * 0.12);
      ctx.lineCap = "round";
      ctx.beginPath();
      ctx.arc(cx, cy - r * 0.14, r * 0.84, Math.PI * 1.14, Math.PI * 1.86);
      ctx.stroke();
    }

    if (!state.optimized && hairStyle !== "beanie") {
      ctx.strokeStyle = hair.hi;
      ctx.lineWidth = Math.max(1.5, r * 0.045);
      ctx.lineCap = "round";
      ctx.beginPath();
      ctx.arc(cx, cy - r * 0.22, r * 0.68, Math.PI * 1.18, Math.PI * 1.48);
      ctx.stroke();
    }
    ctx.restore();
  }

  const SKINS = {
    "classic-orb": {
      id: "classic-orb",
      name: "Classic 3D Orb",
      badge: "Default",
      tagline: "Tactile shaded emoji sphere with warm rim light",
      faceBox: { x: 0, y: 0.02, scale: 1.0 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FACC15",
          shellSecondary: "#EAB308",
          shellHighlight: "#FEF08A",
          shellRim: "#CA8A04",
          shellGlow: "#FACC15",
          sclera: "#FFFFFF",
          iris: "#292524",
          pupil: "#111318",
          ink: "#111318",
          brow: "#1F242D",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#D97706",
          shellHighlight: "#FDE68A",
          shellRim: "#B45309",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#292524",
          pupil: "#111318",
          ink: "#111318",
          brow: "#1F242D",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#DC2626",
          shellHighlight: "#FCA5A5",
          shellRim: "#991B1B",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#292524",
          pupil: "#111318",
          ink: "#111318",
          brow: "#18181B",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        if (!state.optimized && state.glowStrength > 0) {
          ctx.save();
          ctx.shadowColor = hexToRgba(pal.shellGlow, 0.45 * state.glowStrength);
          ctx.shadowBlur = r * 0.45;
          ctx.fillStyle = pal.shellPrimary;
          ctx.beginPath();
          ctx.arc(cx, cy, r, 0, Math.PI * 2);
          ctx.fill();
          ctx.restore();
        }

        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createRadialGradient(
            cx - r * 0.28,
            cy - r * 0.34,
            r * 0.12,
            cx,
            cy,
            r * 1.05
          );
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.45, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        if (!state.optimized) {
          ctx.strokeStyle = hexToRgba(pal.shellRim, 0.35);
          ctx.lineWidth = Math.max(1, r * 0.04);
          ctx.stroke();
        }
      },
      drawOverlay(ctx, g, state) {
        if (state.optimized) return;
        const { cx, cy, r } = g;
        ctx.save();
        ctx.fillStyle = "rgba(255,255,255,0.22)";
        ctx.beginPath();
        ctx.ellipse(cx - r * 0.24, cy - r * 0.54, r * 0.34, r * 0.14, -0.35, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      },
    },

    "matte-minimal": {
      id: "matte-minimal",
      name: "Minimal Pill Badge",
      badge: "UI Native",
      tagline: "Clean ReelCounter monochrome shell with semantic status ring",
      faceBox: { x: 0, y: 0.01, scale: 0.96 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#1A1D24",
          shellSecondary: "#121419",
          shellHighlight: "#262A34",
          shellRim: "#10B981",
          shellGlow: "#10B981",
          sclera: "#F3F5F8",
          iris: "#10B981",
          pupil: "#0A0B0E",
          ink: "#F3F5F8",
          brow: "#E2E6EC",
          blush: "#10B981",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#1A1D24",
          shellSecondary: "#121419",
          shellHighlight: "#262A34",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FEF3C7",
          iris: "#D97706",
          pupil: "#0A0B0E",
          ink: "#FDE68A",
          brow: "#FBBF24",
          blush: "#F59E0B",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#241417",
          shellSecondary: "#140B0D",
          shellHighlight: "#381B20",
          shellRim: "#EF4444",
          shellGlow: "#EF4444",
          sclera: "#FEE2E2",
          iris: "#DC2626",
          pupil: "#0A0B0E",
          ink: "#FCA5A5",
          brow: "#F87171",
          blush: "#EF4444",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const ringW = Math.max(2, r * 0.09);

        if (!state.optimized && state.glowStrength > 0) {
          ctx.save();
          ctx.shadowColor = hexToRgba(pal.shellGlow, 0.45 * state.glowStrength);
          ctx.shadowBlur = r * 0.4;
          ctx.fillStyle = pal.shellPrimary;
          ctx.beginPath();
          ctx.arc(cx, cy, r, 0, Math.PI * 2);
          ctx.fill();
          ctx.restore();
        }

        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createLinearGradient(cx, cy - r, cx, cy + r);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.arc(cx, cy, r - ringW * 0.5, 0, Math.PI * 2);
        ctx.fill();

        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = ringW;
        ctx.beginPath();
        ctx.arc(cx, cy, r - ringW * 0.5, 0, Math.PI * 2);
        ctx.stroke();
      },
    },

    "squishy-blob": {
      id: "squishy-blob",
      name: "Squishy Blob",
      badge: "Organic",
      tagline: "Wobbly jelly silhouette that deforms with every scroll",
      faceBox: { x: 0, y: 0.05, scale: 0.94 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#34D399",
          shellSecondary: "#059669",
          shellHighlight: "#A7F3D0",
          shellRim: "#047857",
          shellGlow: "#34D399",
          sclera: "#FFFFFF",
          iris: "#064E3B",
          pupil: "#0B1215",
          ink: "#062C22",
          brow: "#064E3B",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#D97706",
          shellHighlight: "#FDE68A",
          shellRim: "#B45309",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#451A03",
          pupil: "#111318",
          ink: "#451A03",
          brow: "#451A03",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        2: {
          shellPrimary: "#FB7185",
          shellSecondary: "#E11D48",
          shellHighlight: "#FECDD3",
          shellRim: "#9F1239",
          shellGlow: "#FB7185",
          sclera: "#FFFFFF",
          iris: "#4C0519",
          pupil: "#111318",
          ink: "#4C0519",
          brow: "#4C0519",
          blush: "#FFE4E6",
          accent: "#FB7185",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
          ctx.beginPath();
          ctx.ellipse(cx, cy + r * 0.03, r * 0.98, r * 0.94, 0, 0, Math.PI * 2);
          ctx.fill();
          return;
        }

        const t = state.timeSec * 3.2;
        const wobbleAmp = 0.035 + Math.min(0.08, state.motionEnergy * 0.06);
        const pts = 36;

        ctx.save();
        if (state.glowStrength > 0) {
          ctx.shadowColor = hexToRgba(pal.shellGlow, 0.35 * state.glowStrength);
          ctx.shadowBlur = r * 0.4;
        }

        const grad = ctx.createRadialGradient(
          cx - r * 0.25,
          cy - r * 0.35,
          r * 0.15,
          cx,
          cy + r * 0.1,
          r * 1.1
        );
        grad.addColorStop(0, pal.shellHighlight);
        grad.addColorStop(0.5, pal.shellPrimary);
        grad.addColorStop(1, pal.shellSecondary);
        ctx.fillStyle = grad;

        ctx.beginPath();
        for (let i = 0; i <= pts; i++) {
          const ang = (i / pts) * Math.PI * 2;
          const pear = 1 + 0.06 * Math.sin(ang) - 0.04 * Math.cos(ang * 2);
          const wave =
            1 +
            wobbleAmp * Math.sin(ang * 3 + t) +
            wobbleAmp * 0.6 * Math.cos(ang * 5 - t * 1.3);
          const rad = r * pear * wave;
          const px = cx + Math.cos(ang) * rad;
          const py = cy + Math.sin(ang) * rad;
          if (i === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.closePath();
        ctx.fill();
        ctx.strokeStyle = hexToRgba(pal.shellRim, 0.3);
        ctx.lineWidth = Math.max(1, r * 0.035);
        ctx.stroke();
        ctx.restore();
      },
      drawOverlay(ctx, g, state) {
        if (state.optimized) return;
        const { cx, cy, r } = g;
        ctx.save();
        ctx.fillStyle = "rgba(255,255,255,0.28)";
        ctx.beginPath();
        ctx.ellipse(cx - r * 0.32, cy - r * 0.45, r * 0.2, r * 0.1, -0.5, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      },
    },

    "cyber-bot": {
      id: "cyber-bot",
      name: "Cyber Visor Bot",
      badge: "LED / Sci-Fi",
      tagline: "OLED monitor head with antenna bobble & glowing LED face",
      faceBox: { x: 0, y: 0.04, scale: 0.86 },
      eyeStyle: { useSclera: false, ledGlow: true },
      palettes: {
        0: {
          shellPrimary: "#272B36",
          shellSecondary: "#14171F",
          shellHighlight: "#3A4050",
          shellRim: "#38BDF8",
          shellGlow: "#38BDF8",
          sclera: "#38BDF8",
          iris: "#7DD3FC",
          pupil: "#0EA5E9",
          ink: "#38BDF8",
          brow: "#7DD3FC",
          blush: "#F472B6",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#2B2720",
          shellSecondary: "#171410",
          shellHighlight: "#423B2F",
          shellRim: "#FBBF24",
          shellGlow: "#FBBF24",
          sclera: "#FBBF24",
          iris: "#FDE68A",
          pupil: "#F59E0B",
          ink: "#FBBF24",
          brow: "#FDE68A",
          blush: "#FB923C",
          accent: "#FBBF24",
        },
        2: {
          shellPrimary: "#2D1C21",
          shellSecondary: "#170C10",
          shellHighlight: "#472930",
          shellRim: "#FB7185",
          shellGlow: "#EF4444",
          sclera: "#FB7185",
          iris: "#FECDD3",
          pupil: "#EF4444",
          ink: "#FB7185",
          brow: "#FDA4AF",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const sway = Math.sin(state.timeSec * 4) * 0.06 + state.lookX * 0.14;

        // Antenna stalk + glowing tip
        const baseX = cx;
        const baseY = cy - r * 0.78;
        const tipX = cx + sway * r * 0.5;
        const tipY = cy - r * 1.04;
        ctx.save();
        ctx.strokeStyle = pal.shellHighlight;
        ctx.lineWidth = Math.max(2, r * 0.07);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(baseX, baseY);
        ctx.lineTo(tipX, tipY);
        ctx.stroke();

        ctx.fillStyle = pal.shellRim;
        if (!state.optimized && state.glowStrength > 0) {
          ctx.shadowColor = pal.shellGlow;
          ctx.shadowBlur = r * 0.25;
        }
        ctx.beginPath();
        ctx.arc(tipX, tipY, r * 0.1, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();

        // Side ear pods
        const podW = r * 0.16;
        const podH = r * 0.44;
        ctx.fillStyle = pal.shellHighlight;
        roundedRectPath(ctx, cx - r * 1.02, cy - podH * 0.45, podW, podH, podW * 0.4);
        ctx.fill();
        roundedRectPath(ctx, cx + r * 1.02 - podW, cy - podH * 0.45, podW, podH, podW * 0.4);
        ctx.fill();

        // Outer metallic chassis
        const boxW = r * 1.88;
        const boxH = r * 1.62;
        const bx = cx - boxW / 2;
        const by = cy - boxH / 2 + r * 0.05;
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createLinearGradient(bx, by, bx, by + boxH);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }

        roundedRectPath(ctx, bx, by, boxW, boxH, r * 0.48);
        ctx.fill();
        ctx.strokeStyle = hexToRgba(pal.shellRim, 0.45);
        ctx.lineWidth = Math.max(1.5, r * 0.04);
        ctx.stroke();

        // Dark OLED inner visor
        const pad = r * 0.14;
        ctx.fillStyle = "#080A0F";
        roundedRectPath(
          ctx,
          bx + pad,
          by + pad,
          boxW - pad * 2,
          boxH - pad * 2,
          r * 0.36
        );
        ctx.fill();
      },
      drawOverlay(ctx, g, state) {
        if (state.optimized) return;
        const { cx, cy, r } = g;
        const boxW = r * 1.6;
        const boxH = r * 1.34;
        const bx = cx - boxW / 2;
        const by = cy - boxH / 2 + r * 0.05;
        ctx.save();
        roundedRectPath(ctx, bx, by, boxW, boxH, r * 0.36);
        ctx.clip();

        // Subtle scanlines
        ctx.fillStyle = "rgba(255,255,255,0.035)";
        const step = Math.max(3, r * 0.075);
        for (let y = by; y < by + boxH; y += step * 2) {
          ctx.fillRect(bx, y, boxW, step * 0.6);
        }

        // Diagonal glass reflection
        ctx.fillStyle = "rgba(255,255,255,0.07)";
        ctx.beginPath();
        ctx.moveTo(bx, by);
        ctx.lineTo(bx + boxW * 0.55, by);
        ctx.lineTo(bx + boxW * 0.18, by + boxH);
        ctx.lineTo(bx, by + boxH);
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      },
    },

    "neko-cat": {
      id: "neko-cat",
      name: "Neko Watcher",
      badge: "Companion",
      tagline: "Rounded cat shell with ears that twitch on scroll & alerts",
      faceBox: { x: 0, y: 0.08, scale: 0.92 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FDBA74",
          shellSecondary: "#EA580C",
          shellHighlight: "#FED7AA",
          shellRim: "#C2410C",
          shellGlow: "#FB923C",
          sclera: "#FFFFFF",
          iris: "#15803D",
          pupil: "#111318",
          ink: "#29180B",
          brow: "#431407",
          blush: "#FB7185",
          accent: "#F472B6",
        },
        1: {
          shellPrimary: "#FCD34D",
          shellSecondary: "#D97706",
          shellHighlight: "#FEF08A",
          shellRim: "#B45309",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#B45309",
          pupil: "#111318",
          ink: "#29180B",
          brow: "#431407",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FCA5A5",
          shellSecondary: "#DC2626",
          shellHighlight: "#FECACA",
          shellRim: "#991B1B",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#991B1B",
          pupil: "#111318",
          ink: "#2D0A0A",
          brow: "#450A0A",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const twitch = Math.sin(state.timeSec * 8) * Math.min(0.18, state.motionEnergy * 0.22);

        // Cat ears
        for (const side of [-1, 1]) {
          ctx.save();
          const earBaseX = cx + side * r * 0.56;
          const earBaseY = cy - r * 0.52;
          ctx.translate(earBaseX, earBaseY);
          ctx.rotate(side * (0.28 + twitch));

          ctx.fillStyle = pal.shellPrimary;
          ctx.beginPath();
          ctx.moveTo(-r * 0.28, r * 0.16);
          ctx.quadraticCurveTo(0, -r * 0.62, side * r * 0.16, -r * 0.48);
          ctx.quadraticCurveTo(r * 0.28, -r * 0.2, r * 0.26, r * 0.18);
          ctx.closePath();
          ctx.fill();

          // Inner ear pink
          ctx.fillStyle = hexToRgba(pal.blush, 0.72);
          ctx.beginPath();
          ctx.moveTo(-r * 0.14, r * 0.08);
          ctx.quadraticCurveTo(0, -r * 0.38, side * r * 0.09, -r * 0.29);
          ctx.quadraticCurveTo(r * 0.14, -r * 0.1, r * 0.13, r * 0.08);
          ctx.closePath();
          ctx.fill();
          ctx.restore();
        }

        // Round chubby kitty head
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createRadialGradient(
            cx - r * 0.2,
            cy - r * 0.2,
            r * 0.1,
            cx,
            cy + r * 0.08,
            r * 1.05
          );
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.55, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.ellipse(cx, cy + r * 0.08, r * 0.98, r * 0.9, 0, 0, Math.PI * 2);
        ctx.fill();

        // Forehead tabby stripes (subtle)
        ctx.strokeStyle = hexToRgba(pal.shellRim, 0.32);
        ctx.lineWidth = Math.max(1.5, r * 0.06);
        ctx.lineCap = "round";
        for (const sx of [-0.14, 0, 0.14]) {
          ctx.beginPath();
          ctx.moveTo(cx + r * sx, cy - r * 0.74);
          ctx.lineTo(cx + r * sx * 0.8, cy - r * 0.56);
          ctx.stroke();
        }
      },
    },

    "ghost-boo": {
      id: "ghost-boo",
      name: "Spirit Boo",
      badge: "Playful",
      tagline: "Floating spirit shell with wavy hem & gentle hover",
      faceBox: { x: 0, y: -0.04, scale: 0.92 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#F1F5F9",
          shellSecondary: "#CBD5E1",
          shellHighlight: "#FFFFFF",
          shellRim: "#94A3B8",
          shellGlow: "#E2E8F0",
          sclera: "#FFFFFF",
          iris: "#6366F1",
          pupil: "#0F172A",
          ink: "#0F172A",
          brow: "#334155",
          blush: "#FDA4AF",
          accent: "#818CF8",
        },
        1: {
          shellPrimary: "#FEF3C7",
          shellSecondary: "#FCD34D",
          shellHighlight: "#FFFBEB",
          shellRim: "#F59E0B",
          shellGlow: "#FBBF24",
          sclera: "#FFFFFF",
          iris: "#D97706",
          pupil: "#1E1B4B",
          ink: "#271705",
          brow: "#451A03",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FFE4E6",
          shellSecondary: "#FDA4AF",
          shellHighlight: "#FFF1F2",
          shellRim: "#E11D48",
          shellGlow: "#FB7185",
          sclera: "#FFFFFF",
          iris: "#E11D48",
          pupil: "#18090C",
          ink: "#4C0519",
          brow: "#881337",
          blush: "#FB7185",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const wave = state.optimized ? 0 : state.timeSec * 4.2;

        ctx.save();
        if (!state.optimized && state.glowStrength > 0) {
          ctx.shadowColor = hexToRgba(pal.shellGlow, 0.45 * state.glowStrength);
          ctx.shadowBlur = r * 0.45;
        }

        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createRadialGradient(
            cx - r * 0.22,
            cy - r * 0.35,
            r * 0.1,
            cx,
            cy,
            r * 1.15
          );
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.6, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }

        ctx.beginPath();
        ctx.arc(cx, cy - r * 0.08, r * 0.9, Math.PI, 0, false);
        const rightX = cx + r * 0.9;
        const bottomY = cy + r * 0.86;
        ctx.lineTo(rightX, bottomY);

        // 3 animated wavy scallops along bottom hem
        const scallops = 3;
        const span = r * 1.8;
        const step = span / scallops;
        for (let i = 0; i < scallops; i++) {
          const sx = rightX - i * step;
          const ex = sx - step;
          const midX = (sx + ex) / 2;
          const crest = Math.sin(wave + i * 1.8) * r * 0.08;
          ctx.quadraticCurveTo(
            midX,
            bottomY + (i % 2 === 0 ? 1 : -0.6) * r * 0.22 + crest,
            ex,
            bottomY - crest * 0.5
          );
        }
        ctx.closePath();
        ctx.fill();
        ctx.strokeStyle = hexToRgba(pal.shellRim, 0.28);
        ctx.lineWidth = Math.max(1, r * 0.03);
        ctx.stroke();
        ctx.restore();
      },
    },

    "frosted-glass": {
      id: "frosted-glass",
      name: "Glass Lens",
      badge: "Dynamic Island",
      tagline: "Translucent glassmorphic orb crafted for dark pill overlays",
      faceBox: { x: 0, y: 0.01, scale: 0.98 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#38BDF8",
          shellSecondary: "#6366F1",
          shellHighlight: "#E0F2FE",
          shellRim: "#BAE6FD",
          shellGlow: "#38BDF8",
          sclera: "#FFFFFF",
          iris: "#0284C7",
          pupil: "#090D16",
          ink: "#F8FAFC",
          brow: "#E0F2FE",
          blush: "#F472B6",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#F97316",
          shellHighlight: "#FEF3C7",
          shellRim: "#FDE68A",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#D97706",
          pupil: "#0F172A",
          ink: "#FFFBEB",
          brow: "#FEF3C7",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FB7185",
          shellSecondary: "#DC2626",
          shellHighlight: "#FFE4E6",
          shellRim: "#FECDD3",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#BE123C",
          pupil: "#090D16",
          ink: "#FFF1F2",
          brow: "#FFE4E6",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        if (!state.optimized && state.glowStrength > 0) {
          ctx.shadowColor = hexToRgba(pal.shellGlow, 0.55 * state.glowStrength);
          ctx.shadowBlur = r * 0.45;
        }
        if (state.optimized) {
          ctx.fillStyle = hexToRgba(pal.shellPrimary, 0.38);
        } else {
          const grad = ctx.createLinearGradient(cx - r, cy - r, cx + r, cy + r);
          grad.addColorStop(0, hexToRgba(pal.shellPrimary, 0.42));
          grad.addColorStop(1, hexToRgba(pal.shellSecondary, 0.3));
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        // Inner frosted rim
        ctx.strokeStyle = hexToRgba(pal.shellRim, 0.72);
        ctx.lineWidth = Math.max(1.5, r * 0.055);
        ctx.stroke();
        ctx.restore();
      },
      drawOverlay(ctx, g, state) {
        if (state.optimized) return;
        const { cx, cy, r } = g;
        ctx.save();
        ctx.strokeStyle = "rgba(255,255,255,0.45)";
        ctx.lineWidth = Math.max(1, r * 0.04);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.arc(cx, cy, r * 0.84, Math.PI * 1.12, Math.PI * 1.62);
        ctx.stroke();
        ctx.restore();
      },
    },

    "big-eyes": {
      id: "big-eyes",
      name: "Big-Eye Watcher",
      badge: "32px Readable",
      tagline: "Oversized expressive eyes built for instant Dynamic Island readability",
      faceBox: { x: 0, y: 0.02, scale: 1.0, eyeScale: 1.32, eyeSpread: 1.06, mouthOffsetY: 0.06 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FACC15",
          shellSecondary: "#EAB308",
          shellHighlight: "#FEF08A",
          shellRim: "#CA8A04",
          shellGlow: "#FACC15",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#0F172A",
          ink: "#111318",
          brow: "#1F242D",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#D97706",
          shellHighlight: "#FDE68A",
          shellRim: "#B45309",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#292524",
          pupil: "#111318",
          ink: "#111318",
          brow: "#1F242D",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#DC2626",
          shellHighlight: "#FCA5A5",
          shellRim: "#991B1B",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#292524",
          pupil: "#111318",
          ink: "#111318",
          brow: "#18181B",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
          ctx.beginPath();
          ctx.arc(cx, cy, r, 0, Math.PI * 2);
          ctx.fill();
          return;
        }
        const grad = ctx.createRadialGradient(
          cx - r * 0.24,
          cy - r * 0.32,
          r * 0.12,
          cx,
          cy,
          r * 1.05
        );
        grad.addColorStop(0, pal.shellHighlight);
        grad.addColorStop(0.5, pal.shellPrimary);
        grad.addColorStop(1, pal.shellSecondary);
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();
      },
    },

    "brilliant-geo": {
      id: "brilliant-geo",
      name: "Brilliant PIX",
      badge: "Brilliant.org Style",
      tagline: "Crisp flat-vector squircle with bold ink outline & 2-tone cel shadow",
      faceBox: { x: 0, y: 0.02, scale: 0.94, eyeScale: 1.12 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#00C853",
          shellSecondary: "#009E42",
          shellHighlight: "#69F0AE",
          shellRim: "#111318",
          shellGlow: "#00C853",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#2563EB",
        },
        1: {
          shellPrimary: "#FFB300",
          shellSecondary: "#E09100",
          shellHighlight: "#FFE082",
          shellRim: "#111318",
          shellGlow: "#FFB300",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#2563EB",
        },
        2: {
          shellPrimary: "#FF4D4D",
          shellSecondary: "#D92B2B",
          shellHighlight: "#FF9E9E",
          shellRim: "#111318",
          shellGlow: "#FF4D4D",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FDA4AF",
          accent: "#2563EB",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.82;
        const bx = cx - size / 2;
        const by = cy - size / 2;
        const strokeW = Math.max(2, r * 0.06);

        // Top geometric badge nubs (Brilliant puzzle-block feel)
        ctx.save();
        ctx.fillStyle = pal.accent;
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = strokeW;
        roundedRectPath(ctx, cx - r * 0.28, by - r * 0.16, r * 0.56, r * 0.24, r * 0.08);
        ctx.fill();
        ctx.stroke();

        // Main geometric squircle body
        roundedRectPath(ctx, bx, by, size, size, r * 0.44);
        ctx.fillStyle = pal.shellPrimary;
        ctx.fill();

        // Crisp 2-tone flat cel shadow slice (no blurry gradients)
        ctx.save();
        ctx.clip();
        ctx.fillStyle = pal.shellSecondary;
        ctx.beginPath();
        ctx.moveTo(cx + r * 0.95, cy - r * 0.25);
        ctx.lineTo(cx + r * 0.95, cy + r * 0.95);
        ctx.lineTo(cx - r * 0.55, cy + r * 0.95);
        ctx.quadraticCurveTo(cx + r * 0.45, cy + r * 0.65, cx + r * 0.95, cy - r * 0.25);
        ctx.closePath();
        ctx.fill();
        ctx.restore();

        // Bold crisp vector ink outline
        roundedRectPath(ctx, bx, by, size, size, r * 0.44);
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = strokeW;
        ctx.stroke();
        ctx.restore();
      },
    },

    "brilliant-spark": {
      id: "brilliant-spark",
      name: "Brilliant Puzzle",
      badge: "Geometric",
      tagline: "Rounded octagon vector mascot with faceted cel shading",
      faceBox: { x: 0, y: 0.02, scale: 0.92, eyeScale: 1.15 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#3B82F6",
          shellSecondary: "#1D4ED8",
          shellHighlight: "#93C5FD",
          shellRim: "#111318",
          shellGlow: "#3B82F6",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#F472B6",
          accent: "#FACC15",
        },
        1: {
          shellPrimary: "#F59E0B",
          shellSecondary: "#D97706",
          shellHighlight: "#FDE68A",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#3B82F6",
        },
        2: {
          shellPrimary: "#F43F5E",
          shellSecondary: "#BE123C",
          shellHighlight: "#FDA4AF",
          shellRim: "#111318",
          shellGlow: "#F43F5E",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FECDD3",
          accent: "#FACC15",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const strokeW = Math.max(2, r * 0.06);
        const pts = [];
        for (let i = 0; i < 8; i++) {
          const ang = (i / 8) * Math.PI * 2 + Math.PI / 8;
          pts.push([cx + Math.cos(ang) * r * 1.04, cy + Math.sin(ang) * r * 1.04]);
        }

        ctx.save();
        roundedPolygonPath(ctx, pts, 0.24);
        ctx.fillStyle = pal.shellPrimary;
        ctx.fill();

        // Crisp geometric cel highlight facet at top-left
        ctx.save();
        ctx.clip();
        ctx.fillStyle = pal.shellHighlight;
        ctx.globalAlpha = 0.35;
        ctx.beginPath();
        ctx.moveTo(cx - r * 1.1, cy - r * 1.1);
        ctx.lineTo(cx + r * 0.55, cy - r * 1.1);
        ctx.lineTo(cx - r * 1.1, cy + r * 0.35);
        ctx.closePath();
        ctx.fill();

        // Crisp shadow facet at bottom-right
        ctx.globalAlpha = 1;
        ctx.fillStyle = pal.shellSecondary;
        ctx.beginPath();
        ctx.moveTo(cx + r * 1.1, cy - r * 0.3);
        ctx.lineTo(cx + r * 1.1, cy + r * 1.1);
        ctx.lineTo(cx - r * 0.45, cy + r * 1.1);
        ctx.closePath();
        ctx.fill();
        ctx.restore();

        roundedPolygonPath(ctx, pts, 0.24);
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = strokeW;
        ctx.stroke();
        ctx.restore();
      },
    },

    "boy-avatar": {
      id: "boy-avatar",
      name: "Boy Watcher",
      badge: "Character",
      tagline: "Human boy face with customizable tone, jaw structure & hair",
      faceBox: { x: 0, y: 0.08, scale: 0.82, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#F6C8A0",
          shellSecondary: "#DC9F6E",
          shellHighlight: "#FFE4C8",
          shellRim: "#111318",
          shellGlow: "#10B981",
          sclera: "#FFFFFF",
          iris: "#4B3222",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#1D2028",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#F6C8A0",
          shellSecondary: "#DC9F6E",
          shellHighlight: "#FFE4C8",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#4B3222",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#1D2028",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#F6C8A0",
          shellSecondary: "#DC9F6E",
          shellHighlight: "#FFE4C8",
          shellRim: "#111318",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#4B3222",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#1D2028",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        drawHumanShell(ctx, g, state, pal, false);
      },
      drawOverlay(ctx, g, state, pal) {
        drawHumanHairFront(ctx, g, state, pal, false);
      },
    },

    "girl-avatar": {
      id: "girl-avatar",
      name: "Girl Watcher",
      badge: "Character",
      tagline: "Human girl face with customizable tone, face structure & hair",
      faceBox: { x: 0, y: 0.08, scale: 0.82, eyeScale: 1.08 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FFE0C8",
          shellSecondary: "#F0BC99",
          shellHighlight: "#FFF0E3",
          shellRim: "#111318",
          shellGlow: "#10B981",
          sclera: "#FFFFFF",
          iris: "#5E3724",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#3D2418",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FFE0C8",
          shellSecondary: "#F0BC99",
          shellHighlight: "#FFF0E3",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#5E3724",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#3D2418",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FFE0C8",
          shellSecondary: "#F0BC99",
          shellHighlight: "#FFF0E3",
          shellRim: "#111318",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#5E3724",
          pupil: "#111318",
          ink: "#1A1512",
          brow: "#3D2418",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        drawHumanShell(ctx, g, state, pal, true);
      },
      drawOverlay(ctx, g, state, pal) {
        drawHumanHairFront(ctx, g, state, pal, true);
      },
    },

    "legacy-flat": {
      id: "legacy-flat",
      name: "Legacy Flat Shell",
      badge: "v1 Shell + New Rig",
      tagline: "Original flat v1 circle running the new live expression rig",
      faceBox: { x: 0, y: 0, scale: 1.0 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FACC15",
          shellSecondary: "#FACC15",
          shellHighlight: "#FACC15",
          shellRim: "#EAB308",
          shellGlow: "#FACC15",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#FBBF24",
          shellHighlight: "#FBBF24",
          shellRim: "#D97706",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#F87171",
          shellHighlight: "#F87171",
          shellRim: "#DC2626",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(g.cx, g.cy, g.r, 0, Math.PI * 2);
        ctx.fill();
      },
    },

    "social-instagram": {
      id: "social-instagram",
      name: "Instagram",
      badge: "IG · Social Logo",
      tagline: "Instagram camera squircle turned into a live watching emoji",
      faceBox: { x: 0, y: 0.05, scale: 0.72, eyeScale: 1.08 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#E1306C",
          shellSecondary: "#833AB4",
          shellHighlight: "#FCAF45",
          shellRim: "#FFFFFF",
          shellGlow: "#E1306C",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDE047",
          accent: "#FCAF45",
        },
        1: {
          shellPrimary: "#E1306C",
          shellSecondary: "#833AB4",
          shellHighlight: "#FCAF45",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#FFFBEB",
          brow: "#FEF3C7",
          blush: "#FDE047",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#DC2626",
          shellSecondary: "#991B1B",
          shellHighlight: "#F97316",
          shellRim: "#FCA5A5",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.84;
        const bx = cx - size / 2;
        const by = cy - size / 2;
        ctx.save();
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createLinearGradient(bx, by + size, bx + size, by);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.5, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        roundedRectPath(ctx, bx, by, size, size, r * 0.46);
        ctx.fill();

        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#EF4444" : "#F59E0B";
          ctx.lineWidth = Math.max(2, r * 0.08);
          ctx.stroke();
        }

        // Inner white camera outline + corner flash pip
        const pad = r * 0.19;
        ctx.strokeStyle = "rgba(255,255,255,0.92)";
        ctx.lineWidth = Math.max(1.5, r * 0.065);
        roundedRectPath(ctx, bx + pad, by + pad, size - pad * 2, size - pad * 2, r * 0.3);
        ctx.stroke();

        ctx.fillStyle = "rgba(255,255,255,0.95)";
        ctx.beginPath();
        ctx.arc(cx + r * 0.46, cy - r * 0.46, r * 0.075, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      },
    },

    "social-youtube": {
      id: "social-youtube",
      name: "YouTube",
      badge: "YT · Social Logo",
      tagline: "YouTube crimson play-badge with live reactive face",
      faceBox: { x: 0, y: 0.02, scale: 0.84, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FF0033",
          shellSecondary: "#CC0029",
          shellHighlight: "#FF4D6D",
          shellRim: "#FFFFFF",
          shellGlow: "#FF0033",
          sclera: "#FFFFFF",
          iris: "#18181B",
          pupil: "#09090B",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDA4AF",
          accent: "#FFFFFF",
        },
        1: {
          shellPrimary: "#EA580C",
          shellSecondary: "#C2410C",
          shellHighlight: "#FB923C",
          shellRim: "#FBBF24",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#18181B",
          pupil: "#09090B",
          ink: "#FFFBEB",
          brow: "#FEF3C7",
          blush: "#FDE047",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#B91C1C",
          shellSecondary: "#7F1D1D",
          shellHighlight: "#EF4444",
          shellRim: "#FCA5A5",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FCA5A5",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const w = r * 2.02;
        const h = r * 1.48;
        const bx = cx - w / 2;
        const by = cy - h / 2;

        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        roundedRectPath(ctx, bx, by, w, h, r * 0.4);
        ctx.fill();

        if (!state.optimized) {
          ctx.fillStyle = "rgba(255,255,255,0.12)";
          roundedRectPath(ctx, bx + r * 0.08, by + r * 0.06, w - r * 0.16, h * 0.35, r * 0.3);
          ctx.fill();
        }

        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#FCA5A5" : "#FBBF24";
          ctx.lineWidth = Math.max(2, r * 0.075);
          roundedRectPath(ctx, bx, by, w, h, r * 0.4);
          ctx.stroke();
        }

        // Subtle play triangle emblem centered softly behind eyes
        ctx.fillStyle = "rgba(255,255,255,0.18)";
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.2, cy - r * 0.3);
        ctx.lineTo(cx + r * 0.36, cy);
        ctx.lineTo(cx - r * 0.2, cy + r * 0.3);
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      },
    },

    "social-tiktok": {
      id: "social-tiktok",
      name: "TikTok",
      badge: "TT · Music Note",
      tagline: "Sculpted TikTok ♪ note silhouette with cyan/pink chromatic offset",
      faceBox: { x: -0.05, y: 0.16, scale: 0.78, eyeScale: 1.1 },
      eyeStyle: { useSclera: false, ledGlow: true },
      palettes: {
        0: {
          shellPrimary: "#0F1117",
          shellSecondary: "#07080C",
          shellHighlight: "#25F4EE",
          shellRim: "#FE2C55",
          shellGlow: "#25F4EE",
          sclera: "#FFFFFF",
          iris: "#25F4EE",
          pupil: "#0F1117",
          ink: "#FFFFFF",
          brow: "#25F4EE",
          blush: "#FE2C55",
          accent: "#25F4EE",
        },
        1: {
          shellPrimary: "#18140E",
          shellSecondary: "#0C0A07",
          shellHighlight: "#FBBF24",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FEF3C7",
          iris: "#FBBF24",
          pupil: "#18140E",
          ink: "#FDE68A",
          brow: "#FBBF24",
          blush: "#FB923C",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#1C0D12",
          shellSecondary: "#0D0608",
          shellHighlight: "#FB7185",
          shellRim: "#EF4444",
          shellGlow: "#FE2C55",
          sclera: "#FFE4E6",
          iris: "#FE2C55",
          pupil: "#1C0D12",
          ink: "#FECDD3",
          brow: "#FE2C55",
          blush: "#EF4444",
          accent: "#FE2C55",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const traceNote = (ox, oy) => {
          const x = cx + ox;
          const y = cy + oy;
          // Chunky lower note orb + stem + curved top flag
          ctx.beginPath();
          ctx.ellipse(x - r * 0.06, y + r * 0.18, r * 0.76, r * 0.68, 0, 0, Math.PI * 2);
          ctx.moveTo(x + r * 0.24, y + r * 0.1);
          ctx.lineTo(x + r * 0.24, y - r * 0.94);
          ctx.lineTo(x + r * 0.52, y - r * 0.94);
          ctx.quadraticCurveTo(x + r * 0.56, y - r * 0.64, x + r * 0.9, y - r * 0.54);
          ctx.lineTo(x + r * 0.9, y - r * 0.28);
          ctx.quadraticCurveTo(x + r * 0.6, y - r * 0.34, x + r * 0.52, y - r * 0.52);
          ctx.lineTo(x + r * 0.52, y + r * 0.24);
          ctx.closePath();
        };

        ctx.save();
        // Cyan chromatic shadow
        ctx.fillStyle = state.statusTier === 2 ? "#FB7185" : "#25F4EE";
        traceNote(-r * 0.07, -r * 0.04);
        ctx.fill();

        // Pink chromatic shadow
        ctx.fillStyle = state.statusTier === 1 ? "#F59E0B" : "#FE2C55";
        traceNote(r * 0.07, r * 0.04);
        ctx.fill();

        // Core dark note body
        ctx.fillStyle = pal.shellPrimary;
        traceNote(0, 0);
        ctx.fill();
        ctx.restore();
      },
    },

    "social-facebook": {
      id: "social-facebook",
      name: "Facebook",
      badge: "FB · Social Logo",
      tagline: "Cobalt Facebook rounded badge with friendly live expression",
      faceBox: { x: 0, y: 0.02, scale: 0.9, eyeScale: 1.08 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#1877F2",
          shellSecondary: "#0F56B3",
          shellHighlight: "#60A5FA",
          shellRim: "#93C5FD",
          shellGlow: "#1877F2",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#0F172A",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDA4AF",
          accent: "#FFFFFF",
        },
        1: {
          shellPrimary: "#2563EB",
          shellSecondary: "#1D4ED8",
          shellHighlight: "#93C5FD",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#0F172A",
          ink: "#FEF3C7",
          brow: "#FDE68A",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#DC2626",
          shellSecondary: "#991B1B",
          shellHighlight: "#F87171",
          shellRim: "#FCA5A5",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FCA5A5",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.82;
        const bx = cx - size / 2;
        const by = cy - size / 2;
        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        roundedRectPath(ctx, bx, by, size, size, r * 0.46);
        ctx.fill();

        // Subtle lower-right 'f' watermark arc
        ctx.fillStyle = "rgba(255,255,255,0.16)";
        ctx.font = `900 ${Math.round(r * 1.3)}px system-ui, sans-serif`;
        ctx.textAlign = "right";
        ctx.fillText("f", cx + r * 0.72, cy + r * 0.78);

        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#FCA5A5" : "#F59E0B";
          ctx.lineWidth = Math.max(2, r * 0.08);
          roundedRectPath(ctx, bx, by, size, size, r * 0.46);
          ctx.stroke();
        }
        ctx.restore();
      },
    },

    "social-snapchat": {
      id: "social-snapchat",
      name: "Snapchat",
      badge: "SC · Social Logo",
      tagline: "Snap yellow frame with bold-outlined live ghost watcher",
      faceBox: { x: 0, y: 0.02, scale: 0.78, eyeScale: 1.06 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FFFC00",
          shellSecondary: "#EAB308",
          shellHighlight: "#FEF9C3",
          shellRim: "#111318",
          shellGlow: "#FFFC00",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#D97706",
          shellHighlight: "#FEF08A",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#DC2626",
          shellHighlight: "#FCA5A5",
          shellRim: "#111318",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FDA4AF",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.82;
        const bx = cx - size / 2;
        const by = cy - size / 2;

        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        roundedRectPath(ctx, bx, by, size, size, r * 0.44);
        ctx.fill();

        // White ghost silhouette inside yellow snap tile
        ctx.fillStyle = "#FFFFFF";
        ctx.strokeStyle = "#111318";
        ctx.lineWidth = Math.max(2, r * 0.065);
        ctx.beginPath();
        ctx.arc(cx, cy - r * 0.08, r * 0.62, Math.PI, 0, false);
        ctx.quadraticCurveTo(cx + r * 0.68, cy + r * 0.46, cx + r * 0.82, cy + r * 0.56);
        ctx.quadraticCurveTo(cx + r * 0.55, cy + r * 0.72, cx + r * 0.25, cy + r * 0.64);
        ctx.quadraticCurveTo(cx, cy + r * 0.76, cx - r * 0.25, cy + r * 0.64);
        ctx.quadraticCurveTo(cx - r * 0.55, cy + r * 0.72, cx - r * 0.82, cy + r * 0.56);
        ctx.quadraticCurveTo(cx - r * 0.68, cy + r * 0.46, cx - r * 0.62, cy - r * 0.08);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
        ctx.restore();
      },
    },

    "social-x": {
      id: "social-x",
      name: "X (Twitter)",
      badge: "X · Sculpted Logo",
      tagline: "True sculpted X letterform body with contrasting colored eyebrows",
      faceBox: { x: 0, y: 0.04, scale: 0.78, eyeScale: 1.18, mouthOffsetY: -0.02 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#232732",
          shellSecondary: "#0F1218",
          shellHighlight: "#475066",
          shellRim: "#090B0E",
          shellGlow: "#38BDF8",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#090D14",
          ink: "#F8FAFC",
          brow: "#38BDF8",
          blush: "#F472B6",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#2A241A",
          shellSecondary: "#120F0A",
          shellHighlight: "#524632",
          shellRim: "#090B0E",
          shellGlow: "#F59E0B",
          sclera: "#FEF3C7",
          iris: "#78350F",
          pupil: "#090D14",
          ink: "#FDE68A",
          brow: "#FBBF24",
          blush: "#FB923C",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#321A1F",
          shellSecondary: "#160B0E",
          shellHighlight: "#5E2E37",
          shellRim: "#090B0E",
          shellGlow: "#EF4444",
          sclera: "#FEE2E2",
          iris: "#7F1D1D",
          pupil: "#090D14",
          ink: "#FECDD3",
          brow: "#FB7185",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const strokeW = Math.max(1.8, r * 0.045);

        ctx.save();
        ctx.lineJoin = "round";
        ctx.lineCap = "round";

        // 1. Hollow diagonal '/' bar with true transparent cutouts (evenodd)
        ctx.beginPath();
        // Outer '/' diagonal bar
        ctx.moveTo(cx + r * 0.46, cy - r * 0.92);
        ctx.lineTo(cx + r * 0.92, cy - r * 0.92);
        ctx.lineTo(cx - r * 0.46, cy + r * 0.92);
        ctx.lineTo(cx - r * 0.92, cy + r * 0.92);
        ctx.closePath();

        // Cutout 1: upper-right hollow slot
        ctx.moveTo(cx + r * 0.52, cy - r * 0.77);
        ctx.lineTo(cx + r * 0.14, cy - r * 0.25);
        ctx.lineTo(cx + r * 0.3, cy - r * 0.25);
        ctx.lineTo(cx + r * 0.68, cy - r * 0.77);
        ctx.closePath();

        // Cutout 2: lower-left hollow slot
        ctx.moveTo(cx - r * 0.52, cy + r * 0.77);
        ctx.lineTo(cx - r * 0.14, cy + r * 0.25);
        ctx.lineTo(cx - r * 0.3, cy + r * 0.25);
        ctx.lineTo(cx - r * 0.68, cy + r * 0.77);
        ctx.closePath();

        ctx.fillStyle = pal.shellSecondary;
        ctx.fill("evenodd");
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = strokeW * 0.85;
        ctx.stroke();

        // 2. Solid beveled '\' body + smooth rounded face-bridge junction
        const traceSolidBar = () => {
          ctx.beginPath();
          ctx.moveTo(cx - r * 0.94, cy - r * 0.92);
          ctx.lineTo(cx - r * 0.34, cy - r * 0.92);
          ctx.quadraticCurveTo(cx - r * 0.06, cy - r * 0.48, cx + r * 0.18, cy - r * 0.12);
          ctx.quadraticCurveTo(cx + r * 0.35, cy + r * 0.12, cx + r * 0.94, cy + r * 0.92);
          ctx.lineTo(cx + r * 0.34, cy + r * 0.92);
          ctx.quadraticCurveTo(cx + r * 0.06, cy + r * 0.48, cx - r * 0.18, cy + r * 0.12);
          ctx.quadraticCurveTo(cx - r * 0.35, cy - r * 0.12, cx - r * 0.94, cy - r * 0.92);
          ctx.closePath();
        };

        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createLinearGradient(cx - r, cy - r, cx + r, cy + r);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.45, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        traceSolidBar();
        ctx.fill();
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = strokeW;
        ctx.stroke();

        // Center sculpted face bridge so eyes sit comfortably on the X waist
        ctx.beginPath();
        ctx.ellipse(cx, cy + r * 0.02, r * 0.56, r * 0.44, 0, 0, Math.PI * 2);
        ctx.fill();
        if (!state.optimized) {
          ctx.strokeStyle = "rgba(255,255,255,0.16)";
          ctx.lineWidth = Math.max(1, r * 0.03);
          ctx.beginPath();
          ctx.moveTo(cx - r * 0.8, cy - r * 0.84);
          ctx.lineTo(cx - r * 0.38, cy - r * 0.84);
          ctx.stroke();
        }

        // Subtle status aura outline when warning/over-limit
        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#EF4444" : "#F59E0B";
          ctx.lineWidth = Math.max(1.5, r * 0.045);
          traceSolidBar();
          ctx.stroke();
        }
        ctx.restore();
      },
    },

    "social-reddit": {
      id: "social-reddit",
      name: "Reddit",
      badge: "RD · Social Logo",
      tagline: "Reddit orange Snoo head with bent antenna & live face",
      faceBox: { x: 0, y: 0.08, scale: 0.84, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FF4500",
          shellSecondary: "#CC3700",
          shellHighlight: "#FF7744",
          shellRim: "#111318",
          shellGlow: "#FF4500",
          sclera: "#FFFFFF",
          iris: "#FF4500",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#FF4500",
        },
        1: {
          shellPrimary: "#F59E0B",
          shellSecondary: "#D97706",
          shellHighlight: "#FBBF24",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#D97706",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#DC2626",
          shellSecondary: "#991B1B",
          shellHighlight: "#F87171",
          shellRim: "#111318",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#DC2626",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FCA5A5",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        // Orange Reddit backdrop circle
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        // Snoo bent antenna
        const sway = Math.sin(state.timeSec * 3.5) * 0.05 + state.lookX * 0.1;
        ctx.strokeStyle = "#FFFFFF";
        ctx.lineWidth = Math.max(1.8, r * 0.065);
        ctx.lineCap = "round";
        ctx.lineJoin = "round";
        ctx.beginPath();
        ctx.moveTo(cx, cy - r * 0.56);
        ctx.lineTo(cx + r * (0.14 + sway), cy - r * 0.86);
        ctx.lineTo(cx + r * (0.42 + sway), cy - r * 0.78);
        ctx.stroke();

        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath();
        ctx.arc(cx + r * (0.44 + sway), cy - r * 0.77, r * 0.1, 0, Math.PI * 2);
        ctx.fill();

        // White Snoo ears + white oval head
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.arc(cx + side * r * 0.72, cy - r * 0.04, r * 0.15, 0, Math.PI * 2);
          ctx.fill();
        }
        ctx.beginPath();
        ctx.ellipse(cx, cy + r * 0.1, r * 0.74, r * 0.58, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      },
    },

    "social-threads": {
      id: "social-threads",
      name: "Threads",
      badge: "TH · Social Logo",
      tagline: "Threads dark minimal badge with swirling @ frame",
      faceBox: { x: 0, y: 0.02, scale: 0.8, eyeScale: 1.04 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#141417",
          shellSecondary: "#0A0A0C",
          shellHighlight: "#26262C",
          shellRim: "#FFFFFF",
          shellGlow: "#E4E4E7",
          sclera: "#FFFFFF",
          iris: "#18181B",
          pupil: "#09090B",
          ink: "#FAFAFA",
          brow: "#FAFAFA",
          blush: "#F472B6",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#1A1610",
          shellSecondary: "#0D0B08",
          shellHighlight: "#332B1D",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FEF3C7",
          iris: "#92400E",
          pupil: "#09090B",
          ink: "#FDE68A",
          brow: "#FBBF24",
          blush: "#FB923C",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#241114",
          shellSecondary: "#12080A",
          shellHighlight: "#421D23",
          shellRim: "#EF4444",
          shellGlow: "#EF4444",
          sclera: "#FEE2E2",
          iris: "#991B1B",
          pupil: "#09090B",
          ink: "#FCA5A5",
          brow: "#F87171",
          blush: "#FB7185",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.82;
        const bx = cx - size / 2;
        const by = cy - size / 2;

        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        roundedRectPath(ctx, bx, by, size, size, r * 0.46);
        ctx.fill();

        // Swirling Threads @ halo framing the face
        ctx.strokeStyle = state.statusTier > 0 ? pal.shellRim : "rgba(255,255,255,0.75)";
        ctx.lineWidth = Math.max(1.8, r * 0.065);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.arc(cx, cy, r * 0.78, -0.35, Math.PI * 1.82);
        ctx.stroke();
        ctx.restore();
      },
    },

    "social-linkedin": {
      id: "social-linkedin",
      name: "LinkedIn",
      badge: "IN · Social Logo",
      tagline: "LinkedIn blue badge with crisp 'in' accent & live face",
      faceBox: { x: 0, y: 0.03, scale: 0.88, eyeScale: 1.04 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#0A66C2",
          shellSecondary: "#004182",
          shellHighlight: "#378FE9",
          shellRim: "#70B5F9",
          shellGlow: "#0A66C2",
          sclera: "#FFFFFF",
          iris: "#0F172A",
          pupil: "#090D16",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDA4AF",
          accent: "#FFFFFF",
        },
        1: {
          shellPrimary: "#0284C7",
          shellSecondary: "#0369A1",
          shellHighlight: "#38BDF8",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#0F172A",
          pupil: "#090D16",
          ink: "#FEF3C7",
          brow: "#FDE68A",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#DC2626",
          shellSecondary: "#991B1B",
          shellHighlight: "#F87171",
          shellRim: "#FCA5A5",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FCA5A5",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const size = r * 1.82;
        const bx = cx - size / 2;
        const by = cy - size / 2;
        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        roundedRectPath(ctx, bx, by, size, size, r * 0.36);
        ctx.fill();

        // Subtle 'in' badge mark at top-left corner
        ctx.fillStyle = "rgba(255,255,255,0.22)";
        ctx.font = `800 ${Math.max(8, Math.round(r * 0.34))}px system-ui, sans-serif`;
        ctx.textAlign = "left";
        ctx.fillText("in", bx + r * 0.16, by + r * 0.42);

        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#FCA5A5" : "#F59E0B";
          ctx.lineWidth = Math.max(2, r * 0.08);
          roundedRectPath(ctx, bx, by, size, size, r * 0.36);
          ctx.stroke();
        }
        ctx.restore();
      },
    },

    "social-pinterest": {
      id: "social-pinterest",
      name: "Pinterest",
      badge: "PI · Social Logo",
      tagline: "Pinterest crimson pin-orb with live watching expression",
      faceBox: { x: 0, y: 0.0, scale: 0.9, eyeScale: 1.06 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#E60023",
          shellSecondary: "#AD081B",
          shellHighlight: "#FF4D6A",
          shellRim: "#FFFFFF",
          shellGlow: "#E60023",
          sclera: "#FFFFFF",
          iris: "#18181B",
          pupil: "#09090B",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FDA4AF",
          accent: "#FFFFFF",
        },
        1: {
          shellPrimary: "#EA580C",
          shellSecondary: "#C2410C",
          shellHighlight: "#FB923C",
          shellRim: "#FBBF24",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#18181B",
          pupil: "#09090B",
          ink: "#FEF3C7",
          brow: "#FDE68A",
          blush: "#FDE047",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#991B1B",
          shellSecondary: "#7F1D1D",
          shellHighlight: "#EF4444",
          shellRim: "#FCA5A5",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#111318",
          pupil: "#111318",
          ink: "#FFFFFF",
          brow: "#FFFFFF",
          blush: "#FCA5A5",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        // Crisp white inner pin-tail stem hint at bottom-left
        ctx.strokeStyle = "rgba(255,255,255,0.28)";
        ctx.lineWidth = Math.max(2, r * 0.1);
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.42, cy + r * 0.36);
        ctx.lineTo(cx - r * 0.62, cy + r * 0.78);
        ctx.stroke();

        if (state.statusTier > 0) {
          ctx.strokeStyle = state.statusTier === 2 ? "#FCA5A5" : "#FBBF24";
          ctx.lineWidth = Math.max(2, r * 0.08);
          ctx.beginPath();
          ctx.arc(cx, cy, r * 0.96, 0, Math.PI * 2);
          ctx.stroke();
        }
        ctx.restore();
      },
    },

    "sport-football": {
      id: "sport-football",
      name: "Football",
      badge: "Sports · Soccer",
      tagline: "Classic soccer ball with perimeter pentagon patches & live face",
      faceBox: { x: 0, y: 0.02, scale: 0.88, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#F8FAFC",
          shellSecondary: "#CBD5E1",
          shellHighlight: "#FFFFFF",
          shellRim: "#111318",
          shellGlow: "#10B981",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#10B981",
        },
        1: {
          shellPrimary: "#FEF3C7",
          shellSecondary: "#FDE68A",
          shellHighlight: "#FFFBEB",
          shellRim: "#D97706",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#78350F",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FEE2E2",
          shellSecondary: "#FCA5A5",
          shellHighlight: "#FFF1F2",
          shellRim: "#DC2626",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#7F1D1D",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        ctx.save();
        ctx.clip();
        // Subtle bottom crescent cel shadow
        ctx.fillStyle = pal.shellSecondary;
        ctx.beginPath();
        ctx.arc(cx + r * 0.14, cy + r * 0.22, r * 0.98, 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(cx - r * 0.08, cy - r * 0.12, r * 0.96, 0, Math.PI * 2);
        ctx.fill();

        // Perimeter black pentagon patches (keep center open for eyes/mouth)
        const patches = [
          [0, -0.92, 0.28],
          [0.88, -0.32, 0.26],
          [-0.88, -0.32, 0.26],
          [0.62, 0.78, 0.26],
          [-0.62, 0.78, 0.26],
        ];
        ctx.strokeStyle = "rgba(17, 19, 24, 0.22)";
        ctx.lineWidth = Math.max(1.2, r * 0.035);
        for (const [px, py, pr] of patches) {
          const pcx = cx + px * r;
          const pcy = cy + py * r;
          const pts = [];
          for (let i = 0; i < 5; i++) {
            const a = (i / 5) * Math.PI * 2 - Math.PI / 2;
            pts.push([pcx + Math.cos(a) * pr * r, pcy + Math.sin(a) * pr * r]);
          }
          ctx.fillStyle = "#181A20";
          ctx.beginPath();
          pts.forEach(([x, y], idx) => (idx === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y)));
          ctx.closePath();
          ctx.fill();

          // Seam radiating inward
          ctx.beginPath();
          ctx.moveTo(pcx, pcy);
          ctx.lineTo(cx + px * r * 0.56, cy + py * r * 0.56);
          ctx.stroke();
        }
        ctx.restore();

        ctx.strokeStyle = state.statusTier > 0 ? pal.shellRim : "#111318";
        ctx.lineWidth = Math.max(2, r * 0.06);
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      },
    },

    "sport-basketball": {
      id: "sport-basketball",
      name: "Basketball",
      badge: "Sports · Hoops",
      tagline: "Burnt-orange basketball with curved seam ribs & live face",
      faceBox: { x: 0, y: 0.02, scale: 0.9, eyeScale: 1.04 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#F97316",
          shellSecondary: "#C2410C",
          shellHighlight: "#FDBA74",
          shellRim: "#1C1917",
          shellGlow: "#F97316",
          sclera: "#FFFFFF",
          iris: "#1C1917",
          pupil: "#0C0A09",
          ink: "#1C1917",
          brow: "#1C1917",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#F59E0B",
          shellSecondary: "#B45309",
          shellHighlight: "#FDE68A",
          shellRim: "#1C1917",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#1C1917",
          pupil: "#0C0A09",
          ink: "#1C1917",
          brow: "#1C1917",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#EF4444",
          shellSecondary: "#991B1B",
          shellHighlight: "#FCA5A5",
          shellRim: "#1C1917",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#1C1917",
          pupil: "#0C0A09",
          ink: "#1C1917",
          brow: "#1C1917",
          blush: "#FECDD3",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createRadialGradient(cx - r * 0.25, cy - r * 0.3, r * 0.1, cx, cy, r);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.55, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        // Seam lines clipped inside ball (subtle across middle, curved on sides)
        ctx.save();
        ctx.clip();
        ctx.strokeStyle = "rgba(28, 25, 23, 0.42)";
        ctx.lineWidth = Math.max(1.8, r * 0.055);
        // Side curved ribs
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.arc(cx + side * r * 1.18, cy, r * 0.72, 0, Math.PI * 2);
          ctx.stroke();
        }
        // Subtle vertical & horizontal seams behind face
        ctx.strokeStyle = "rgba(28, 25, 23, 0.22)";
        ctx.beginPath();
        ctx.moveTo(cx, cy - r);
        ctx.lineTo(cx, cy + r);
        ctx.moveTo(cx - r, cy + r * 0.12);
        ctx.lineTo(cx + r, cy + r * 0.12);
        ctx.stroke();
        ctx.restore();

        ctx.strokeStyle = "#1C1917";
        ctx.lineWidth = Math.max(2, r * 0.06);
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      },
    },

    "sport-cricket-bat": {
      id: "sport-cricket-bat",
      name: "Cricket Bat",
      badge: "Sports · Sleek Bat",
      tagline: "Thin sculpted willow cricket bat with pop-out cartoon eyes & contrasting brows",
      faceBox: { x: 0, y: 0.18, scale: 0.72, eyeScale: 1.18, eyeSpread: 1.04 },
      eyeStyle: { useSclera: true, ledGlow: false, scleraOutline: true },
      palettes: {
        0: {
          shellPrimary: "#EBB874",
          shellSecondary: "#C4843D",
          shellHighlight: "#FAD9A6",
          shellRim: "#10B981",
          shellGlow: "#10B981",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#1E140B",
          brow: "#B91C1C",
          blush: "#FB7185",
          accent: "#10B981",
        },
        1: {
          shellPrimary: "#EBB874",
          shellSecondary: "#C4843D",
          shellHighlight: "#FAD9A6",
          shellRim: "#F59E0B",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#78350F",
          pupil: "#111318",
          ink: "#1E140B",
          brow: "#92400E",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#EBB874",
          shellSecondary: "#C4843D",
          shellHighlight: "#FAD9A6",
          shellRim: "#EF4444",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#7F1D1D",
          pupil: "#111318",
          ink: "#1E140B",
          brow: "#DC2626",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const strokeW = Math.max(1.8, r * 0.048);
        ctx.save();
        // Pivot around the face center so pop-out eyes stay aligned on the slim blade
        ctx.translate(cx, cy + r * 0.18);
        ctx.rotate(-0.14);
        ctx.translate(0, -r * 0.18);

        // Pommel knob & slim wrapped grip handle
        const hw = r * 0.16;
        ctx.fillStyle = "#111318";
        ctx.beginPath();
        ctx.ellipse(0, -r * 1.06, hw * 0.78, r * 0.075, 0, 0, Math.PI * 2);
        ctx.fill();

        ctx.fillStyle = pal.shellRim;
        ctx.strokeStyle = "#111318";
        ctx.lineWidth = strokeW;
        roundedRectPath(ctx, -hw / 2, -r * 1.02, hw, r * 0.64, r * 0.06);
        ctx.fill();
        ctx.stroke();

        // Diagonal rubber grip texture stripes
        ctx.strokeStyle = "rgba(17, 19, 24, 0.35)";
        ctx.lineWidth = Math.max(1.1, r * 0.032);
        for (const gy of [-0.9, -0.78, -0.66, -0.54]) {
          ctx.beginPath();
          ctx.moveTo(-hw * 0.42, gy * r);
          ctx.lineTo(hw * 0.42, (gy - 0.04) * r);
          ctx.stroke();
        }

        // Thin sculpted willow blade (eyes intentionally pop slightly past blade edges)
        const bw = r * 0.58;
        const topY = -r * 0.42;
        const botY = r * 1.02;
        const traceBlade = () => {
          ctx.beginPath();
          ctx.moveTo(-hw * 0.48, topY);
          ctx.lineTo(hw * 0.48, topY);
          ctx.lineTo(bw * 0.48, topY + r * 0.24);
          ctx.lineTo(bw * 0.52, botY - r * 0.22);
          ctx.quadraticCurveTo(bw * 0.48, botY, 0, botY + r * 0.05);
          ctx.quadraticCurveTo(-bw * 0.48, botY, -bw * 0.52, botY - r * 0.22);
          ctx.lineTo(-bw * 0.48, topY + r * 0.24);
          ctx.closePath();
        };

        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createLinearGradient(-bw * 0.5, 0, bw * 0.5, 0);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.55, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        traceBlade();
        ctx.fill();

        // Wood bevel V-splice & spine ridge
        ctx.save();
        ctx.clip();
        ctx.fillStyle = pal.shellSecondary;
        ctx.globalAlpha = 0.42;
        ctx.beginPath();
        ctx.moveTo(-hw * 0.48, topY);
        ctx.lineTo(0, topY + r * 0.2);
        ctx.lineTo(hw * 0.48, topY);
        ctx.closePath();
        ctx.fill();

        ctx.strokeStyle = "rgba(130, 75, 22, 0.28)";
        ctx.lineWidth = Math.max(1.3, r * 0.036);
        ctx.beginPath();
        ctx.moveTo(0, botY - r * 0.24);
        ctx.lineTo(0, botY + r * 0.02);
        ctx.stroke();
        ctx.restore();

        ctx.strokeStyle = "#111318";
        ctx.lineWidth = strokeW;
        traceBlade();
        ctx.stroke();
        ctx.restore();
      },
    },

    "sport-tennis": {
      id: "sport-tennis",
      name: "Tennis Ball",
      badge: "Sports · Court",
      tagline: "Optic-lime tennis ball with curved white court seams",
      faceBox: { x: 0, y: 0.02, scale: 0.88, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#BEF264",
          shellSecondary: "#84CC16",
          shellHighlight: "#ECFCCB",
          shellRim: "#365314",
          shellGlow: "#A3E635",
          sclera: "#FFFFFF",
          iris: "#1A2E05",
          pupil: "#111318",
          ink: "#1A2E05",
          brow: "#1A2E05",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FACC15",
          shellSecondary: "#CA8A04",
          shellHighlight: "#FEF08A",
          shellRim: "#713F12",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#422006",
          pupil: "#111318",
          ink: "#271705",
          brow: "#271705",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#DC2626",
          shellHighlight: "#FCA5A5",
          shellRim: "#7F1D1D",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#450A0A",
          pupil: "#111318",
          ink: "#2D0A0A",
          brow: "#2D0A0A",
          blush: "#FECDD3",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        if (state.optimized) {
          ctx.fillStyle = pal.shellPrimary;
        } else {
          const grad = ctx.createRadialGradient(cx - r * 0.25, cy - r * 0.3, r * 0.1, cx, cy, r);
          grad.addColorStop(0, pal.shellHighlight);
          grad.addColorStop(0.55, pal.shellPrimary);
          grad.addColorStop(1, pal.shellSecondary);
          ctx.fillStyle = grad;
        }
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        // Crisp white tennis ball seams on left & right flanks
        ctx.save();
        ctx.clip();
        ctx.strokeStyle = "#FFFFFF";
        ctx.lineWidth = Math.max(2.2, r * 0.085);
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.arc(cx + side * r * 1.18, cy, r * 0.66, 0, Math.PI * 2);
          ctx.stroke();
        }
        ctx.restore();

        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = Math.max(1.8, r * 0.05);
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      },
    },

    "sport-baseball": {
      id: "sport-baseball",
      name: "Baseball",
      badge: "Sports · Diamond",
      tagline: "Cream baseball with iconic curved red stitches",
      faceBox: { x: 0, y: 0.02, scale: 0.86, eyeScale: 1.05 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FAF9F6",
          shellSecondary: "#E2E8F0",
          shellHighlight: "#FFFFFF",
          shellRim: "#DC2626",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#DC2626",
        },
        1: {
          shellPrimary: "#FEF3C7",
          shellSecondary: "#FDE68A",
          shellHighlight: "#FFFBEB",
          shellRim: "#D97706",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#78350F",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#FFE4E6",
          shellSecondary: "#FDA4AF",
          shellHighlight: "#FFF1F2",
          shellRim: "#B91C1C",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#7F1D1D",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#F43F5E",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        ctx.save();
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.fill();

        ctx.save();
        ctx.clip();
        ctx.strokeStyle = pal.shellRim;
        ctx.lineWidth = Math.max(1.5, r * 0.045);
        ctx.lineCap = "round";
        for (const side of [-1, 1]) {
          const arcCx = cx + side * r * 1.18;
          const arcR = r * 0.65;
          ctx.beginPath();
          ctx.arc(arcCx, cy, arcR, 0, Math.PI * 2);
          ctx.stroke();

          // Red cross stitches along arc
          for (let deg = -52; deg <= 52; deg += 26) {
            const ang = ((side > 0 ? 180 + deg : deg) * Math.PI) / 180;
            const sx = arcCx + Math.cos(ang) * arcR;
            const sy = cy + Math.sin(ang) * arcR;
            ctx.beginPath();
            ctx.moveTo(sx - r * 0.06, sy - r * 0.04);
            ctx.lineTo(sx + r * 0.06, sy + r * 0.04);
            ctx.stroke();
          }
        }
        ctx.restore();

        ctx.strokeStyle = "#1E293B";
        ctx.lineWidth = Math.max(1.8, r * 0.05);
        ctx.beginPath();
        ctx.arc(cx, cy, r, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      },
    },

    "sport-trophy": {
      id: "sport-trophy",
      name: "Gold Trophy",
      badge: "Sports · Win",
      tagline: "Championship gold trophy cup for streaks & goals kept",
      faceBox: { x: 0, y: -0.1, scale: 0.72, eyeScale: 1.06 },
      eyeStyle: { useSclera: true, ledGlow: false },
      palettes: {
        0: {
          shellPrimary: "#FACC15",
          shellSecondary: "#CA8A04",
          shellHighlight: "#FEF08A",
          shellRim: "#111318",
          shellGlow: "#FACC15",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#38BDF8",
        },
        1: {
          shellPrimary: "#FBBF24",
          shellSecondary: "#B45309",
          shellHighlight: "#FDE68A",
          shellRim: "#111318",
          shellGlow: "#F59E0B",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FB7185",
          accent: "#F59E0B",
        },
        2: {
          shellPrimary: "#F87171",
          shellSecondary: "#B91C1C",
          shellHighlight: "#FCA5A5",
          shellRim: "#111318",
          shellGlow: "#EF4444",
          sclera: "#FFFFFF",
          iris: "#1E293B",
          pupil: "#111318",
          ink: "#111318",
          brow: "#111318",
          blush: "#FECDD3",
          accent: "#EF4444",
        },
      },
      drawShell(ctx, g, state, pal) {
        const { cx, cy, r } = g;
        const strokeW = Math.max(1.8, r * 0.05);
        ctx.save();

        // Trophy side handles
        ctx.strokeStyle = pal.shellSecondary;
        ctx.lineWidth = Math.max(3, r * 0.11);
        for (const side of [-1, 1]) {
          ctx.beginPath();
          ctx.arc(cx + side * r * 0.68, cy - r * 0.24, r * 0.34, -Math.PI * 0.45, Math.PI * 0.55, side < 0);
          ctx.stroke();
        }

        // Stem & pedestal base
        ctx.fillStyle = pal.shellSecondary;
        ctx.fillRect(cx - r * 0.14, cy + r * 0.46, r * 0.28, r * 0.34);
        ctx.fillStyle = "#1E293B";
        ctx.strokeStyle = "#111318";
        ctx.lineWidth = strokeW;
        roundedRectPath(ctx, cx - r * 0.46, cy + r * 0.74, r * 0.92, r * 0.24, r * 0.08);
        ctx.fill();
        ctx.stroke();

        // Golden cup bowl
        ctx.fillStyle = pal.shellPrimary;
        ctx.beginPath();
        ctx.moveTo(cx - r * 0.76, cy - r * 0.78);
        ctx.lineTo(cx + r * 0.76, cy - r * 0.78);
        ctx.bezierCurveTo(cx + r * 0.78, cy + r * 0.25, cx + r * 0.38, cy + r * 0.54, cx, cy + r * 0.54);
        ctx.bezierCurveTo(cx - r * 0.38, cy + r * 0.54, cx - r * 0.78, cy + r * 0.25, cx - r * 0.76, cy - r * 0.78);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
        ctx.restore();
      },
    },
  };

  const SOCIAL_APP_SKIN_MAP = {
    Instagram: "social-instagram",
    "YT Shorts": "social-youtube",
    YouTube: "social-youtube",
    TikTok: "social-tiktok",
    Facebook: "social-facebook",
    Snapchat: "social-snapchat",
    "X (Twitter)": "social-x",
    Reddit: "social-reddit",
    Threads: "social-threads",
    LinkedIn: "social-linkedin",
    Pinterest: "social-pinterest",
  };

  const SKIN_CATEGORIES = [
    {
      id: "social",
      label: "Social Logos",
      title: "Social Media Logos (Live Apps)",
      skins: [
        "social-instagram",
        "social-youtube",
        "social-tiktok",
        "social-facebook",
        "social-snapchat",
        "social-x",
        "social-reddit",
        "social-threads",
        "social-linkedin",
        "social-pinterest",
      ],
    },
    {
      id: "sports",
      label: "Sports",
      title: "Sports Equipment & Balls",
      skins: [
        "sport-football",
        "sport-basketball",
        "sport-cricket-bat",
        "sport-tennis",
        "sport-baseball",
        "sport-trophy",
      ],
    },
    {
      id: "face",
      label: "Face",
      title: "Face (Boy & Girl)",
      skins: ["boy-avatar", "girl-avatar"],
    },
    {
      id: "brilliant",
      label: "Brilliant",
      title: "Geometric / Brilliant Style",
      skins: ["brilliant-geo", "brilliant-spark", "matte-minimal"],
    },
    {
      id: "emoji",
      label: "Emoji",
      title: "Emoji & Orbs",
      skins: ["classic-orb", "big-eyes", "legacy-flat"],
    },
    {
      id: "companion",
      label: "Companions",
      title: "Companions & FX",
      skins: ["squishy-blob", "cyber-bot", "neko-cat", "ghost-boo", "frosted-glass"],
    },
  ];

  const SKIN_ORDER = [
    "classic-orb",
    "big-eyes",
    "brilliant-geo",
    "brilliant-spark",
    "boy-avatar",
    "girl-avatar",
    "social-instagram",
    "social-youtube",
    "social-tiktok",
    "social-facebook",
    "social-snapchat",
    "social-x",
    "social-reddit",
    "social-threads",
    "social-linkedin",
    "social-pinterest",
    "sport-football",
    "sport-basketball",
    "sport-cricket-bat",
    "sport-tennis",
    "sport-baseball",
    "sport-trophy",
    "matte-minimal",
    "squishy-blob",
    "cyber-bot",
    "neko-cat",
    "ghost-boo",
    "frosted-glass",
    "legacy-flat",
  ];

  ns.SKINS = SKINS;
  ns.SKIN_ORDER = SKIN_ORDER;
  ns.SKIN_CATEGORIES = SKIN_CATEGORIES;
  ns.SOCIAL_APP_SKIN_MAP = SOCIAL_APP_SKIN_MAP;
  ns.AVATAR_OPTIONS = AVATAR_OPTIONS;
  ns.hexToRgba = hexToRgba;
})(window);
