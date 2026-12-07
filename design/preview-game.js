function gardenPreviewGame(rules, messages, labels) {
  const makeRound = () => ({
    lane: 1, tankPosition: 1, module: "seed", water: rules.startingWater,
    sprouts: rules.startingSprouts, wave: 0, waveTick: 0, time: 0, spawnIndex: 0,
    waveWait: 0, shiftUntil: 0, fireAt: 0, vines: [0, 0, 0], bugs: [],
    planting: false, notice: "running", values: {}, shot: null
  });
  let game = makeRound();
  const say = (notice, values = {}) => Object.assign(game, { notice, values });

  function command(action, args) {
    if (action === "toggle-plant") {
      if (!game.planting && game.water < rules.vineCost) {
        say("lowWater");
        return;
      }
      game.planting = !game.planting;
      say(game.planting ? "chooseLane" : "running");
      return;
    }
    if (args.module) {
      game.module = args.module;
      game.planting = false;
      say("moduleChanged", { module: labels[args.module] });
      return;
    }
    const lane = args.lane;
    const laneLabel = labels[["left", "center", "right"][lane]];
    if (!laneLabel) return;
    if (game.planting) {
      if (game.vines[lane] > game.time) {
        say("vineExists");
        return;
      }
      if (game.water < rules.vineCost) {
        say("lowWater");
        return;
      }
      game.vines[lane] = game.time + rules.vineDuration;
      game.water -= rules.vineCost;
      game.planting = false;
      say("planted", { lane: laneLabel });
    } else if (lane !== game.lane) {
      if (game.time < game.shiftUntil) {
        say("switching");
        return;
      }
      game.lane = lane;
      game.shiftUntil = game.time + rules.switchCooldown;
      say("laneChanged", { lane: laneLabel });
    }
  }

  function advance() {
    const g = game;
    const wave = rules.waves[g.wave];
    g.time++;
    const travel = g.lane - g.tankPosition;
    g.tankPosition += Math.sign(travel) * Math.min(Math.abs(travel), .34);
    if (g.time % rules.waterEvery === 0) g.water = Math.min(g.water + 1, rules.waterCap);
    if (g.shot && g.shot.until <= g.time) g.shot = null;
    if (g.waveWait) {
      if (g.time < g.waveWait) return;
      g.wave++;
      g.waveTick = 0;
      g.spawnIndex = 0;
      g.waveWait = 0;
      say("nextWave");
      return;
    }

    g.waveTick++;
    while (g.spawnIndex < wave.length && wave[g.spawnIndex][0] <= g.waveTick) {
      const [, lane, kind] = wave[g.spawnIndex++];
      g.bugs.push({ lane, kind, progress: 0, health: rules.enemies[kind].life, slowUntil: 0 });
    }
    for (const bug of g.bugs) {
      const onVine = g.vines[bug.lane] > g.time && bug.progress >= rules.vineFrom && bug.progress <= rules.vineTo;
      const percent = onVine ? rules.vineSlowPercent : bug.slowUntil > g.time ? rules.mintSlowPercent : 100;
      bug.progress += Math.max(1, Math.floor(rules.enemies[bug.kind].speed * percent / 100));
    }

    const before = g.bugs.length;
    g.bugs = g.bugs.filter(bug => bug.progress < rules.goal);
    if (g.bugs.length < before) {
      g.sprouts = Math.max(0, g.sprouts - (before - g.bugs.length));
      say("sproutLost", { sprouts: g.sprouts });
      if (g.sprouts === 0) return "finish-loss";
    }
    if (g.time >= g.fireAt && g.tankPosition === g.lane) {
      const target = g.bugs.filter(bug => bug.lane === g.lane).sort((a, b) => b.progress - a.progress)[0];
      if (target) {
        const module = rules.modules[g.module];
        target.health -= module.damage;
        target.slowUntil = Math.max(target.slowUntil, g.time + module.slow);
        g.fireAt = g.time + module.interval;
        g.shot = { lane: target.lane, progress: target.progress, until: g.time + rules.shotVisibleTicks, module: g.module };
        if (target.health <= 0) g.bugs.splice(g.bugs.indexOf(target), 1);
      }
    }
    if (g.spawnIndex === wave.length && g.bugs.length === 0) {
      if (g.wave === rules.waves.length - 1) return "finish-win";
      g.waveWait = g.time + rules.waveGap;
    }
  }

  const interpolate = (message, values) =>
    messages[message].replace(/\{(\w+)\}/g, (_, key) => values[key] ?? "");
  function bindings(phase) {
    return {
      wave: labels.wave + " " + (game.wave + 1) + "/" + rules.waves.length,
      sprouts: labels.sprouts + " " + game.sprouts + "/" + rules.startingSprouts,
      water: labels.water + " " + game.water + "/" + rules.waterCap,
      notice: phase === "running" ? interpolate(game.notice, game.values) : interpolate(phase, { sprouts: game.sprouts, waves: rules.waves.length, wave: game.wave + 1 }),
      leftSelected: game.lane === 0 && !game.planting, centerSelected: game.lane === 1 && !game.planting,
      rightSelected: game.lane === 2 && !game.planting, seedSelected: game.module === "seed" && !game.planting,
      mintSelected: game.module === "mint" && !game.planting, plantSelected: game.planting,
      plantLabel: game.planting ? labels.cancelPlant : labels.plant + " · " + rules.vineCost + " 水滴"
    };
  }
  return { get round() { return game; }, reset: () => { game = makeRound(); }, advance, command, bindings };
}
