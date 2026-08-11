import * as THREE from "three";

const stage = document.querySelector(".architecture-stage");
const canvas = document.querySelector("#architectureScene");
const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

if (stage && canvas && !reducedMotion) {
  setupArchitectureScene(stage, canvas);
}

function setupArchitectureScene(sceneStage, sceneCanvas) {
  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({
      canvas: sceneCanvas,
      alpha: true,
      antialias: true,
      powerPreference: "high-performance"
    });
  } catch (_error) {
    sceneStage.classList.add("three-fallback");
    return;
  }

  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.65));
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.18;
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFShadowMap;

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(44, 1, 0.1, 60);
  const laptop = new THREE.Group();
  const lidPivot = new THREE.Group();
  const screenCanvas = document.createElement("canvas");
  const screenContext = screenCanvas.getContext("2d");
  const screenTexture = new THREE.CanvasTexture(screenCanvas);
  const state = {
    activeIndex: window.holosArchitectureState?.index || 0,
    visible: true,
    open: 0,
    pointerX: 0,
    pointerY: 0,
    targetPointerX: 0,
    targetPointerY: 0,
    frameId: 0,
    disposed: false
  };

  screenCanvas.width = 1200;
  screenCanvas.height = 720;
  screenTexture.colorSpace = THREE.SRGBColorSpace;
  screenTexture.anisotropy = Math.min(8, renderer.capabilities.getMaxAnisotropy());

  const darkMetal = new THREE.MeshStandardMaterial({ color: 0x171c24, metalness: 0.86, roughness: 0.24 });
  const edgeMetal = new THREE.MeshStandardMaterial({ color: 0x2a3039, metalness: 0.92, roughness: 0.2 });
  const keyMaterial = new THREE.MeshStandardMaterial({ color: 0x0d1117, metalness: 0.28, roughness: 0.62 });
  const screenMaterial = new THREE.MeshBasicMaterial({
    map: screenTexture,
    toneMapped: false,
    depthTest: false,
    depthWrite: false
  });

  const screenFrame = new THREE.Mesh(roundedPanelGeometry(5.45, 3.42, 0.19, 0.17), darkMetal);
  screenFrame.position.y = 1.72;
  screenFrame.castShadow = true;
  screenFrame.receiveShadow = true;
  lidPivot.add(screenFrame);

  const screenDisplay = new THREE.Mesh(new THREE.PlaneGeometry(5.06, 3.03), screenMaterial);
  screenDisplay.position.set(0, 1.72, 0.16);
  screenDisplay.renderOrder = 3;
  lidPivot.add(screenDisplay);

  const cameraDot = new THREE.Mesh(new THREE.SphereGeometry(0.022, 12, 8), new THREE.MeshBasicMaterial({ color: 0x29313b }));
  cameraDot.position.set(0, 3.31, 0.118);
  lidPivot.add(cameraDot);

  lidPivot.position.set(0, -1.69, -0.08);
  laptop.add(lidPivot);

  const base = new THREE.Mesh(roundedPanelGeometry(5.72, 3.48, 0.2, 0.16), edgeMetal);
  base.rotation.x = -Math.PI / 2;
  base.position.set(0, -1.73, 1.52);
  base.castShadow = true;
  base.receiveShadow = true;
  laptop.add(base);

  const keyboardDeck = new THREE.Mesh(roundedPanelGeometry(5.28, 2.98, 0.035, 0.12), darkMetal);
  keyboardDeck.rotation.x = -Math.PI / 2;
  keyboardDeck.position.set(0, -1.61, 1.37);
  keyboardDeck.receiveShadow = true;
  laptop.add(keyboardDeck);

  const hinge = new THREE.Mesh(new THREE.CylinderGeometry(0.09, 0.09, 4.76, 32), edgeMetal);
  hinge.rotation.z = Math.PI / 2;
  hinge.position.set(0, -1.65, -0.02);
  hinge.castShadow = true;
  laptop.add(hinge);

  const keyGeometry = new THREE.BoxGeometry(0.31, 0.055, 0.23);
  const keyRows = 5;
  const keyColumns = 13;
  const keys = new THREE.InstancedMesh(keyGeometry, keyMaterial, keyRows * keyColumns);
  const keyMatrix = new THREE.Matrix4();
  let keyIndex = 0;
  for (let row = 0; row < keyRows; row += 1) {
    for (let column = 0; column < keyColumns; column += 1) {
      const x = (column - (keyColumns - 1) / 2) * 0.38;
      const z = 0.28 + row * 0.32;
      keyMatrix.makeTranslation(x, -1.555, z);
      keys.setMatrixAt(keyIndex, keyMatrix);
      keyIndex += 1;
    }
  }
  keys.instanceMatrix.needsUpdate = true;
  keys.castShadow = true;
  keys.receiveShadow = true;
  laptop.add(keys);

  const trackpad = new THREE.Mesh(roundedPanelGeometry(2.05, 1.05, 0.025, 0.1), new THREE.MeshStandardMaterial({ color: 0x20262e, metalness: 0.72, roughness: 0.32 }));
  trackpad.rotation.x = -Math.PI / 2;
  trackpad.position.set(0, -1.55, 2.36);
  laptop.add(trackpad);

  const frontLip = new THREE.Mesh(new THREE.BoxGeometry(5.2, 0.08, 0.12), new THREE.MeshStandardMaterial({ color: 0x353c46, metalness: 0.9, roughness: 0.18 }));
  frontLip.position.set(0, -1.76, 3.23);
  laptop.add(frontLip);

  scene.add(laptop);

  const floor = new THREE.Mesh(new THREE.PlaneGeometry(15, 9), new THREE.ShadowMaterial({ color: 0x000000, opacity: 0.34 }));
  floor.rotation.x = -Math.PI / 2;
  floor.position.set(0, -1.87, 1.4);
  floor.receiveShadow = true;
  scene.add(floor);

  scene.add(new THREE.HemisphereLight(0xdceeff, 0x07080b, 1.15));

  const keyLight = new THREE.DirectionalLight(0xffffff, 3.2);
  keyLight.position.set(-3.2, 5.8, 6.4);
  keyLight.castShadow = true;
  keyLight.shadow.mapSize.set(1024, 1024);
  keyLight.shadow.camera.near = 0.5;
  keyLight.shadow.camera.far = 22;
  scene.add(keyLight);

  const cyanLight = new THREE.PointLight(0x55ddff, 24, 13, 2);
  cyanLight.position.set(4.5, 1.8, 4.8);
  scene.add(cyanLight);

  const amberLight = new THREE.PointLight(0xffb340, 18, 12, 2);
  amberLight.position.set(-4.6, 0.2, 3.3);
  scene.add(amberLight);

  function resize() {
    const bounds = sceneStage.getBoundingClientRect();
    const width = Math.max(1, bounds.width);
    const height = Math.max(1, bounds.height);
    renderer.setSize(width, height, false);
    camera.aspect = width / height;
    const mobile = width < 680;
    const tablet = width < 980;
    camera.fov = mobile ? 51 : tablet ? 47 : 42;
    camera.position.set(mobile ? 0 : 0.55, mobile ? 0.2 : 0.1, mobile ? 10.8 : tablet ? 9.1 : 8.35);
    laptop.position.set(mobile ? 0 : tablet ? 0.7 : 1.05, mobile ? -0.72 : -0.25, mobile ? 0.72 : 0.3);
    laptop.userData.baseY = laptop.position.y;
    laptop.scale.setScalar(mobile ? 0.7 : tablet ? 0.9 : 1);
    camera.lookAt(laptop.position.x * 0.4, mobile ? -0.65 : -0.45, 0.95);
    camera.updateProjectionMatrix();
    drawScreen(state.activeIndex);
  }

  function setActive(index) {
    state.activeIndex = Math.min(4, Math.max(0, Number(index) || 0));
    drawScreen(state.activeIndex);
  }

  function handleStageChange(event) {
    setActive(event.detail?.index || 0);
  }

  function updatePointer(clientX, clientY) {
    const bounds = sceneStage.getBoundingClientRect();
    state.targetPointerX = ((clientX - bounds.left) / Math.max(1, bounds.width) - 0.5) * 2;
    state.targetPointerY = ((clientY - bounds.top) / Math.max(1, bounds.height) - 0.5) * 2;
  }

  function handlePointerMove(event) {
    updatePointer(event.clientX, event.clientY);
  }

  function handlePointerLeave() {
    state.targetPointerX = 0;
    state.targetPointerY = 0;
  }

  function handleTouchMove(event) {
    const touch = event.touches?.[0];
    if (touch) updatePointer(touch.clientX, touch.clientY);
  }

  function render(time) {
    if (state.disposed) return;
    const seconds = time * 0.001;
    state.open += (1 - state.open) * 0.055;
    state.pointerX += (state.targetPointerX - state.pointerX) * 0.055;
    state.pointerY += (state.targetPointerY - state.pointerY) * 0.055;

    const easedOpen = 1 - Math.pow(1 - state.open, 4);
    lidPivot.rotation.x = THREE.MathUtils.lerp(-1.12, -0.065, easedOpen);
    laptop.rotation.x = -0.035 + state.pointerY * 0.025;
    laptop.rotation.y = -0.12 + state.pointerX * 0.075 + state.activeIndex * 0.012;
    laptop.rotation.z = -0.016 + Math.sin(seconds * 0.42) * 0.004;
    laptop.position.y = (laptop.userData.baseY || 0) + Math.sin(seconds * 0.7) * 0.012;

    renderer.render(scene, camera);
    if (!sceneStage.classList.contains("three-ready")) {
      sceneStage.classList.add("three-ready");
    }
    if (state.visible && !document.hidden) {
      state.frameId = window.requestAnimationFrame(render);
    }
  }

  const observer = new IntersectionObserver((entries) => {
    const visible = entries.some((entry) => entry.isIntersecting);
    if (visible === state.visible) return;
    state.visible = visible;
    if (visible && !document.hidden) {
      window.cancelAnimationFrame(state.frameId);
      state.frameId = window.requestAnimationFrame(render);
    } else {
      window.cancelAnimationFrame(state.frameId);
    }
  }, { rootMargin: "18% 0px" });

  function handleVisibility() {
    if (!document.hidden && state.visible) {
      window.cancelAnimationFrame(state.frameId);
      state.frameId = window.requestAnimationFrame(render);
    } else {
      window.cancelAnimationFrame(state.frameId);
    }
  }

  function handleContextLost(event) {
    event.preventDefault();
    sceneStage.classList.remove("three-ready");
    sceneStage.classList.add("three-fallback");
  }

  function cleanup() {
    state.disposed = true;
    observer.disconnect();
    window.cancelAnimationFrame(state.frameId);
    window.removeEventListener("resize", resize);
    window.removeEventListener("holos:architecture-stage", handleStageChange);
    document.removeEventListener("visibilitychange", handleVisibility);
    sceneStage.removeEventListener("pointermove", handlePointerMove);
    sceneStage.removeEventListener("pointerleave", handlePointerLeave);
    sceneStage.removeEventListener("touchmove", handleTouchMove);
    sceneCanvas.removeEventListener("webglcontextlost", handleContextLost);
    renderer.dispose();
    screenTexture.dispose();
    [darkMetal, edgeMetal, keyMaterial, screenMaterial].forEach((material) => material.dispose());
    scene.traverse((object) => object.geometry?.dispose?.());
  }

  window.addEventListener("resize", resize, { passive: true });
  window.addEventListener("holos:architecture-stage", handleStageChange);
  document.addEventListener("visibilitychange", handleVisibility);
  sceneStage.addEventListener("pointermove", handlePointerMove, { passive: true });
  sceneStage.addEventListener("pointerleave", handlePointerLeave);
  sceneStage.addEventListener("touchmove", handleTouchMove, { passive: true });
  sceneCanvas.addEventListener("webglcontextlost", handleContextLost);
  window.addEventListener("pagehide", cleanup, { once: true });
  observer.observe(sceneStage);

  resize();
  setActive(state.activeIndex);
  document.fonts?.ready.then(() => drawScreen(state.activeIndex));
  state.frameId = window.requestAnimationFrame(render);

  function drawScreen(activeIndex) {
    const context = screenContext;
    const width = screenCanvas.width;
    const height = screenCanvas.height;
    const labels = ["CHANNEL", "VOICE", "REASON", "WORKFLOW", "SYSTEMS"];
    const events = ["VOICE.INPUT_STREAM", "TURN.COMMITTED", "INTENT.ROUTED", "TOOL.SCOPE_CHECKED", "OUTCOME.AUDITED"];
    const titles = ["Phone or browser", "Stream and turn", "Intent and policy", "Verify and act", "Outcome and audit"];
    const colors = ["#55ddff", "#55ddff", "#e6ff63", "#ff7594", "#ffb340"];

    context.clearRect(0, 0, width, height);
    context.fillStyle = "#080b10";
    context.fillRect(0, 0, width, height);

    const ambient = context.createLinearGradient(0, 0, width, height);
    ambient.addColorStop(0, "rgba(255,179,64,0.08)");
    ambient.addColorStop(0.48, "rgba(255,255,255,0)");
    ambient.addColorStop(1, "rgba(85,221,255,0.1)");
    context.fillStyle = ambient;
    context.fillRect(0, 0, width, height);

    context.strokeStyle = "rgba(255,255,255,0.11)";
    context.lineWidth = 1;
    context.beginPath();
    context.moveTo(56, 92);
    context.lineTo(width - 56, 92);
    context.stroke();

    context.fillStyle = "#f4f7f6";
    context.font = "650 25px Manrope, Arial, sans-serif";
    context.fillText("HOLOS", 56, 58);
    context.fillStyle = "rgba(244,247,246,0.48)";
    context.font = "500 14px SFMono-Regular, Consolas, monospace";
    context.fillText("REQUEST TRACE / LIVE", 178, 58);
    context.fillStyle = "#60e6ad";
    context.beginPath();
    context.arc(width - 142, 53, 6, 0, Math.PI * 2);
    context.fill();
    context.fillStyle = "rgba(244,247,246,0.66)";
    context.fillText("CONNECTED", width - 124, 58);

    const startX = 105;
    const endX = width - 105;
    const routeY = 238;
    const stepGap = (endX - startX) / 4;
    const lineGradient = context.createLinearGradient(startX, routeY, endX, routeY);
    lineGradient.addColorStop(0, "rgba(85,221,255,0.88)");
    lineGradient.addColorStop(0.52, "rgba(230,255,99,0.72)");
    lineGradient.addColorStop(0.76, "rgba(255,117,148,0.78)");
    lineGradient.addColorStop(1, "rgba(255,179,64,0.88)");
    context.strokeStyle = lineGradient;
    context.lineWidth = 3;
    context.beginPath();
    context.moveTo(startX, routeY);
    context.lineTo(endX, routeY);
    context.stroke();

    for (let index = 0; index < 5; index += 1) {
      const x = startX + stepGap * index;
      const active = index === activeIndex;
      context.save();
      context.shadowColor = colors[index];
      context.shadowBlur = active ? 28 : 0;
      context.fillStyle = active ? colors[index] : "#141a22";
      context.strokeStyle = active ? colors[index] : "rgba(255,255,255,0.22)";
      context.lineWidth = active ? 3 : 2;
      context.beginPath();
      context.arc(x, routeY, active ? 20 : 14, 0, Math.PI * 2);
      context.fill();
      context.stroke();
      context.restore();

      context.fillStyle = active ? "#f4f7f6" : "rgba(244,247,246,0.42)";
      context.font = `${active ? "650" : "500"} 13px Manrope, Arial, sans-serif`;
      context.textAlign = "center";
      context.fillText(labels[index], x, routeY + 55);
      context.fillStyle = "rgba(244,247,246,0.28)";
      context.font = "500 11px SFMono-Regular, Consolas, monospace";
      context.fillText(`0${index + 1}`, x, routeY - 44);
    }
    context.textAlign = "left";

    roundRect(context, 56, 340, width - 112, 305, 18);
    context.fillStyle = "rgba(255,255,255,0.035)";
    context.fill();
    context.strokeStyle = "rgba(255,255,255,0.1)";
    context.stroke();

    context.fillStyle = colors[activeIndex];
    context.font = "500 13px SFMono-Regular, Consolas, monospace";
    context.fillText(events[activeIndex], 88, 385);
    context.fillStyle = "#f5f8f7";
    context.font = "570 35px Manrope, Arial, sans-serif";
    context.fillText(titles[activeIndex], 88, 440);
    context.fillStyle = "rgba(244,247,246,0.48)";
    context.font = "500 14px Manrope, Arial, sans-serif";
    context.fillText("Typed boundary", 88, 495);
    context.fillText("Policy state", 88, 541);
    context.fillText("Trace", 88, 587);

    const values = ["NORMALIZED", activeIndex < 2 ? "OBSERVED" : "ENFORCED", `evt_${String(activeIndex + 1).padStart(2, "0")}8f31`];
    values.forEach((value, index) => {
      context.fillStyle = index === 1 ? colors[activeIndex] : "rgba(244,247,246,0.82)";
      context.font = "550 14px SFMono-Regular, Consolas, monospace";
      context.textAlign = "right";
      context.fillText(value, width - 88, 495 + index * 46);
    });
    context.textAlign = "left";
    screenTexture.needsUpdate = true;
  }
}

function roundedPanelGeometry(width, height, depth, radius) {
  const x = -width / 2;
  const y = -height / 2;
  const shape = new THREE.Shape();
  shape.moveTo(x + radius, y);
  shape.lineTo(x + width - radius, y);
  shape.quadraticCurveTo(x + width, y, x + width, y + radius);
  shape.lineTo(x + width, y + height - radius);
  shape.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  shape.lineTo(x + radius, y + height);
  shape.quadraticCurveTo(x, y + height, x, y + height - radius);
  shape.lineTo(x, y + radius);
  shape.quadraticCurveTo(x, y, x + radius, y);
  const geometry = new THREE.ExtrudeGeometry(shape, {
    depth,
    bevelEnabled: true,
    bevelSegments: 3,
    bevelSize: Math.min(0.045, radius * 0.25),
    bevelThickness: Math.min(0.035, depth * 0.3),
    curveSegments: 10
  });
  geometry.center();
  geometry.computeVertexNormals();
  return geometry;
}

function roundRect(context, x, y, width, height, radius) {
  context.beginPath();
  context.moveTo(x + radius, y);
  context.lineTo(x + width - radius, y);
  context.quadraticCurveTo(x + width, y, x + width, y + radius);
  context.lineTo(x + width, y + height - radius);
  context.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  context.lineTo(x + radius, y + height);
  context.quadraticCurveTo(x, y + height, x, y + height - radius);
  context.lineTo(x, y + radius);
  context.quadraticCurveTo(x, y, x + radius, y);
  context.closePath();
}
