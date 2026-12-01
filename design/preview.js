(() => {
  const spec = JSON.parse(document.getElementById("pico-design-spec").textContent);
  const app = document.getElementById("app");
  const indexById = collection => Object.fromEntries(collection.map(item => [item.id, item]));
  const nodes = indexById(spec.nodes);
  const actions = indexById(spec.actions);
  const states = indexById(spec.states);
  const transitions = indexById(spec.transitions);
  const surface = spec.surfaces[0];
  const theme = spec.theme;
  const { rules, labels, messages } = nodes["garden-board"].props;
  const game = gardenPreviewGame(rules, messages, labels);
  const dataCase = new URLSearchParams(location.search).get("case");
  let phase = spec.dataCases[dataCase]?.state ?? spec.initialStateId;
  let mounted = {};
  let scheduledLoad;
  let board;
  let currentWidth;

  const themeColor = role => window.PicoTheme.colorScheme?.[role] ||
    "var(--sui-" + role.replace(/[A-Z]/g, match => "-" + match.toLowerCase()) + ")";
  const colors = name => theme.brandColors[name] ?? themeColor(name);

  function dispatch(id, input = {}) {
    const action = actions[id];
    if (action.type === "transition") {
      const transition = transitions[action.transitionId];
      if (transition.from !== phase) return;
      if (transition.to === "running" && phase !== "paused") game.reset();
      phase = transition.to;
      render();
    } else if (phase === "running") {
      game.command(id, { ...action.payload, ...input });
      update();
    }
  }

  function responsiveLayout(node) {
    const overrides = spec.responsiveRules.filter(rule => {
      const { minWidthDp = 0, maxWidthDp = Infinity } = rule.when;
      return rule.surfaceId === surface.id && minWidthDp <= currentWidth && currentWidth <= maxWidthDp;
    }).flatMap(rule => rule.overrides).find(rule => rule.nodeId === node.id);
    return overrides?.layout ?? node.layout;
  }

  function create(id) {
    const node = nodes[id];
    if (node.visibleInStates && !node.visibleInStates.includes(phase)) return null;
    let element;
    if (node.kind === "domain_visual") {
      board = gardenDiorama(node, theme.brandColors, dispatch, () => game.round, () => phase);
      element = board.element;
    } else if (node.kind === "spatialui") {
      element = document.createElement(node.component);
      for (const [key, value] of Object.entries(node.props)) {
        if (key !== "emphasis" && !key.startsWith("selected-")) element.setAttribute(key, value);
      }
      for (const [event, action] of Object.entries(node.events)) {
        element.addEventListener(event, () => dispatch(action));
      }
    } else if (node.kind === "text") {
      element = document.createElement(node.id === "title" ? "h1" : "p");
      element.textContent = node.content;
      if (node.id === "notice") element.setAttribute("role", "status");
      const type = theme.typography[node.textStyle.typography];
      element.style.fontSize = type.sizeDp + "px";
      element.style.lineHeight = type.lineHeightDp + "px";
      element.style.fontWeight = type.weight;
      element.style.color = colors(node.textStyle.color);
    } else {
      element = document.createElement("div");
      const layout = responsiveLayout(node);
      if (layout) {
        element.style.flexDirection = layout.mode === "column" ? "column" : "row";
        if (layout.gapDp) element.style.gap = layout.gapDp + "px";
        if (layout.paddingDp) element.style.padding = layout.paddingDp + "px";
        if (layout.align) element.style.alignItems = layout.align;
        if (layout.justify) element.style.justifyContent = layout.justify;
      }
    }
    element.id = id;
    element.dataset.kind = node.kind;
    mounted[id] = element;
    if (node.appearance?.fill) {
      element.dataset.designSurface = node.id;
      element.style.setProperty("--pico-design-surface-fill", colors(node.appearance.fill));
    }
    for (const childId of node.children ?? []) {
      const child = create(childId);
      if (child) element.appendChild(child);
    }
    return element;
  }

  function setAttribute(element, name, value) {
    if (element.getAttribute(name) !== value) element.setAttribute(name, value);
  }

  function update() {
    const bindings = game.bindings(phase);
    for (const [id, element] of Object.entries(mounted)) {
      const node = nodes[id];
      if (node.kind === "text" && node.bindings?.text) {
        const value = bindings[node.bindings.text];
        if (element.textContent !== value) element.textContent = value;
      } else if (node.kind === "spatialui") {
        if (node.bindings?.text) setAttribute(element, "text", bindings[node.bindings.text]);
        const selected = Boolean(bindings[node.bindings?.selected]);
        if (node.bindings?.selected) setAttribute(element, "aria-pressed", String(selected));
        const active = selected || node.props.emphasis === "primary";
        setAttribute(element, "container-color", active ? colors(node.props["selected-container-color"]) : themeColor("fillPrimary"));
        setAttribute(element, "content-color", active ? colors(node.props["selected-content-color"]) : themeColor("labelPrimaryLight"));
      }
    }
    board.paint();
  }

  function setWindowSize() {
    currentWidth = Math.min(app.clientWidth || surface.defaultSize.width, surface.maxSize.width);
    const t = Math.max(0, Math.min(1, (currentWidth - surface.minSize.width) / (surface.defaultSize.width - surface.minSize.width)));
    const height = surface.minSize.height + t * (surface.defaultSize.height - surface.minSize.height);
    app.style.setProperty("--window-height", height + "px");
  }

  function render() {
    setWindowSize();
    board?.dispose();
    mounted = {};
    app.dataset.phase = phase;
    app.replaceChildren(create(states[phase].surfaceRoots[surface.id]));
    update();
    clearTimeout(scheduledLoad);
    if (phase === "loading") scheduledLoad = setTimeout(() => dispatch(nodes["garden-board"].events.ready), 420);
  }

  app.style.setProperty("--window-width", surface.defaultSize.width + "px");
  render();
  window.addEventListener("resize", () => {
    const previous = currentWidth;
    setWindowSize();
    if (currentWidth !== previous) render();
  });
  document.addEventListener("visibilitychange", () => {
    if (document.hidden && phase === "running") dispatch(nodes.pause.events["click-action"]);
  });
  setInterval(() => {
    if (phase !== "running") return;
    const event = game.advance();
    if (event) dispatch(nodes["garden-board"].events[event]);
    else update();
  }, rules.tickMs);
})();
