function gardenDiorama(node, palette, dispatch, getRound, getPhase) {
  const scene = node.props.scene;
  const rules = node.props.rules;
  const figure = document.createElement("div");
  figure.setAttribute("role", "img");
  figure.setAttribute("aria-label", node.accessibilityLabel);
  figure.style.aspectRatio = scene.webAspect;
  const canvas = figure.appendChild(document.createElement("canvas"));
  const context = canvas.getContext("2d");
  const yaw = scene.webYawDeg * Math.PI / 180;
  const pitch = scene.webPitchDeg * Math.PI / 180;
  const laneColors = [palette.sage, palette.gold, palette.aqua];
  let width = 0;
  let height = 0;
  let scale = 1;
  let hitTargets = [];
  let hover = -1;

  const point = (x, y, z) => {
    const screenX = Math.cos(yaw) * x + Math.sin(yaw) * z;
    const depth = Math.cos(yaw) * z - Math.sin(yaw) * x;
    const perspective = 1 + depth * .38;
    return [
      width * .50 + screenX * scale * perspective,
      height * .46 + (Math.sin(pitch) * depth - Math.cos(pitch) * y) * scale * perspective
    ];
  };

  function fillShade(hex, amount) {
    const rgb = [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
    return "rgb(" + rgb.map(value => Math.max(0, Math.min(255, value + amount))).join(",") + ")";
  }

  function face(vertices, fill) {
    context.fillStyle = fill;
    context.beginPath();
    vertices.forEach(([x, y], index) => index ? context.lineTo(x, y) : context.moveTo(x, y));
    context.closePath();
    context.fill();
  }

  function block(x, y, z, w, h, d, color) {
    const l = x - w / 2, r = x + w / 2, far = z - d / 2, near = z + d / 2;
    const t = y + h;
    face([point(l, t, far), point(l, t, near), point(l, y, near), point(l, y, far)], fillShade(color, -34));
    face([point(r, t, far), point(r, y, far), point(r, y, near), point(r, t, near)], fillShade(color, -23));
    face([point(l, t, near), point(r, t, near), point(r, y, near), point(l, y, near)], fillShade(color, -17));
    face([point(l, t, far), point(r, t, far), point(r, t, near), point(l, t, near)], fillShade(color, 5));
  }

  function ellipse(x, y, rx, ry, angle, fill) {
    context.fillStyle = fill;
    context.beginPath();
    context.ellipse(x, y, rx, ry, angle, 0, Math.PI * 2);
    context.fill();
  }

  function groundShadow(x, y, z, w, h, opacity = .18) {
    const [sx, sy] = point(x, y, z);
    context.globalAlpha = opacity;
    ellipse(sx + 3, sy + 4, w * scale, h * scale, yaw / 2, palette.ink);
    context.globalAlpha = 1;
  }

  function bead(x, y, z, size, color, stretch = 1, angle = 0) {
    const [sx, sy] = point(x, y, z);
    const radius = Math.max(1, size * scale * (1 + z * .25));
    const base = context.createRadialGradient(sx - radius * .3, sy - radius * .42, radius * .05, sx, sy, radius * 1.15);
    base.addColorStop(0, fillShade(color, 43));
    base.addColorStop(.62, color);
    base.addColorStop(1, fillShade(color, -38));
    ellipse(sx, sy, radius, radius * stretch, angle, base);
  }

  function sprout(x, y, z, height, color = palette.leaf) {
    block(x, y, z, .005, height, .005, palette.leafDark);
    bead(x - height * .22, y + height * .75, z, height * .42, color, .49, .58);
    bead(x + height * .28, y + height * .95, z - .006, height * .44, color, .52, -.65);
  }

  function entrance(x, z, color) {
    block(x, .003, z, .121, .014, .065, palette.terracotta);
    block(x, .016, z, .103, .056, .045, color);
    block(x, .017, z + .025, .067, .038, .022, palette.track);
    block(x, .073, z, .109, .009, .048, palette.cream);
    bead(x, .086, z, .011, color);
  }

  function greenhouse(live) {
    const x = 0, z = scene.greenhouseZM;
    block(x, 0, z, .132, .012, .059, palette.terracotta);
    block(x, .012, z, .116, .029, .048, palette.glass);
    for (const pane of [-.047, -.016, .016, .047]) {
      block(x + pane, .014, z + .024, .006, .031, .005, palette.greenhouse);
    }
    block(x, .041, z, .128, .007, .055, palette.cream);
    block(x, .048, z - .006, .112, .007, .043, palette.greenhouse);
    for (let index = 0; index < rules.startingSprouts; index++) {
      const seedX = x + (index - 1) * .028;
      bead(seedX, .063, z, .0075, index < live ? palette.leaf : palette.track, .8);
    }
  }

  function tank(x, z, module) {
    groundShadow(x, .002, z, .057, .026);
    for (const side of [-1, 1]) {
      block(x + side * .039, .008, z, .022, .024, .086, palette.track);
      for (const axle of [-.023, .003, .026]) {
        bead(x + side * .05, .021, z + axle, .009, palette.rim);
        bead(x + side * .052, .021, z + axle, .004, palette.track);
      }
    }
    block(x, .027, z, .077, .024, .080, palette.tank);
    block(x, .049, z + .005, .057, .008, .060, palette.tankTop);
    bead(x, .061, z + .009, .027, palette.cream, .60);
    bead(x, .073, z, .020, module === "mint" ? palette.mintBlue : palette.tankTop, .60);
    block(x, .063, z - .039, .017, .015, .060, module === "mint" ? palette.mintBlue : palette.tankTop);
    block(x, .061, z - .068, .026, .019, .015, palette.cream);
    for (const side of [-1, 1]) bead(x + side * .022, .037, z + .045, .006, palette.active);
    sprout(x, .077, z + .012, .037, module === "mint" ? palette.mintBlue : palette.leaf);
  }

  function bug(x, z, kind, slow, time, hp) {
    const shell = kind === "shell";
    const size = shell ? .032 : .025;
    const color = shell ? palette.shell : palette.jumper;
    const bob = shell ? 0 : Math.abs(Math.sin(time * .48 + x * 10)) * .010;
    groundShadow(x, .002, z, size * 1.2, size * .6);
    bead(x, .024 + bob, z, size, color, .75);
    if (shell) {
      bead(x, .038, z - .008, size * .84, palette.shellDark, .57);
      for (const dx of [-.013, .013]) bead(x + dx, .045, z - .008, .006, palette.cream);
    }
    for (const side of [-1, 1]) {
      bead(x + side * .010, .029 + bob, z + .020, .009, palette.white);
      bead(x + side * .010, .028 + bob, z + .024, .004, palette.ink);
    }
    if (slow) bead(x, .073, z, .008, palette.mintBlue);
    const [sx, sy] = point(x, .059 + bob, z);
    context.fillStyle = palette.track;
    context.fillRect(sx - 9, sy, 18, 3);
    context.fillStyle = palette.cream;
    context.fillRect(sx - 9, sy, 18 * hp / rules.enemies[kind].life, 3);
  }

  function vine(x, z) {
    block(x, .002, z, .077, .012, .043, palette.terracotta);
    for (const side of [-1, 0, 1]) {
      sprout(x + side * .022, .012, z + Math.abs(side) * .009, side === 0 ? .053 : .039);
    }
  }

  function sign(x, lane, active, planting) {
    const z = scene.signZM;
    block(x, .003, z, .083, .010, .046, palette.terracotta);
    block(x, .013, z, .011, .064, .012, palette.track);
    const highlighted = active || hover === lane || planting;
    const color = highlighted ? palette.active : laneColors[lane];
    block(x, .066, z, .085, .041, .016, palette.cream);
    block(x, .070, z + .009, .075, .033, .005, color);
    const chevron = [point(x - .014, .086, z + .016), point(x, .099, z + .016), point(x + .014, .086, z + .016)];
    context.beginPath();
    chevron.forEach(([sx, sy], index) => index ? context.lineTo(sx, sy) : context.moveTo(sx, sy));
    context.lineWidth = 3;
    context.lineCap = "round";
    context.lineJoin = "round";
    context.strokeStyle = palette.ink;
    context.stroke();
    const p = point(x, .087, z);
    hitTargets.push({ x: p[0], y: p[1], radius: scale * .049, lane });
  }

  function paint() {
    const bounds = figure.getBoundingClientRect();
    const deviceScale = Math.min(2, window.devicePixelRatio || 1);
    width = bounds.width;
    height = bounds.height;
    if (!width || !height || !context) return;
    if (canvas.width !== Math.round(width * deviceScale) || canvas.height !== Math.round(height * deviceScale)) {
      canvas.width = Math.round(width * deviceScale);
      canvas.height = Math.round(height * deviceScale);
    }
    context.setTransform(deviceScale, 0, 0, deviceScale, 0, 0);
    context.clearRect(0, 0, width, height);
    const phase = getPhase();
    if (phase === "loading" || phase === "error") return;
    scale = Math.min(width * .81 / (scene.widthM * 1.06), height / .43);
    hitTargets = [];
    const current = getRound();
    const boardDepth = scene.lengthM;
    groundShadow(0, -.050, .045, scene.widthM * .49, .107, .11);
    block(0, -.064, .011, scene.widthM, .042, boardDepth + .073, palette.terracotta);
    block(0, -.026, .008, scene.widthM + .016, .022, boardDepth + .091, palette.rim);
    block(0, -.007, .003, scene.widthM - .011, .009, boardDepth + .058, palette.board);
    block(0, .001, scene.driveZM, scene.widthM * .93, .006, .093, palette.rim);
    scene.laneXM.forEach((x, index) => {
      block(x, .002, -.047, .165, .007, boardDepth * .67, laneColors[index]);
      for (let tile = 0; tile < 5; tile++) {
        const z = .072 - tile * .053;
        block(x, .010, z, .169, .001, .002, fillShade(laneColors[index], -18));
      }
      entrance(x, scene.portalZM, laneColors[index]);
    });
    for (const x of [-.327, -.106, .106, .327]) {
      for (const z of [-.162, -.100, -.041, .020, .146]) {
        bead(x, .015, z, .013, palette.divider, .70);
        bead(x + .004, .027, z - .004, .008, palette.leaf, .80);
      }
    }

    const pieces = [];
    const bugZ = progress => scene.portalZM + (scene.goalZM - scene.portalZM) * progress / rules.goal;
    const vineZ = bugZ((rules.vineFrom + rules.vineTo) / 2);
    current.vines.forEach((until, lane) => {
      if (until > current.time) pieces.push({ z: vineZ, draw: () => vine(scene.laneXM[lane], vineZ) });
    });
    current.bugs.forEach(item => {
      const x = scene.laneXM[item.lane], z = bugZ(item.progress);
      const slowed = item.slowUntil > current.time ||
        (current.vines[item.lane] > current.time && item.progress >= rules.vineFrom && item.progress <= rules.vineTo);
      pieces.push({ z, draw: () => bug(x, z, item.kind, slowed, current.time, item.health) });
    });
    const tankX = scene.laneXM[0] + (scene.laneXM.at(-1) - scene.laneXM[0]) * current.tankPosition / 2;
    pieces.push({ z: scene.driveZM, draw: () => tank(tankX, scene.driveZM, current.module) });
    pieces.sort((a, b) => a.z - b.z).forEach(piece => piece.draw());
    if (current.shot) {
      const shot = current.shot;
      const distance = (shot.until - current.time) / rules.shotVisibleTicks;
      const start = scene.driveZM - .051;
      const z = bugZ(shot.progress) + (start - bugZ(shot.progress)) * distance;
      bead(scene.laneXM[shot.lane], .076 + Math.sin(Math.PI * distance) * .032, z, .008,
        shot.module === "mint" ? palette.mintBlue : palette.active);
    }
    scene.laneXM.forEach((x, index) => sign(x, index, index === current.lane, current.planting));
    greenhouse(current.sprouts);
  }

  function laneAt(event) {
    const box = canvas.getBoundingClientRect();
    return hitTargets.find(target => Math.hypot(event.clientX - box.left - target.x, event.clientY - box.top - target.y) < target.radius)?.lane ?? -1;
  }

  canvas.addEventListener("pointermove", event => {
    if (getPhase() !== "running") return;
    hover = laneAt(event);
    canvas.style.cursor = hover >= 0 ? "pointer" : "default";
    paint();
  });
  canvas.addEventListener("pointerleave", () => { hover = -1; paint(); });
  canvas.addEventListener("click", event => {
    const lane = laneAt(event);
    if (lane >= 0 && getPhase() === "running") dispatch(node.events["pick-lane"], { lane });
  });
  const observer = new ResizeObserver(paint);
  observer.observe(figure);
  return { element: figure, paint, dispose: () => observer.disconnect() };
}
