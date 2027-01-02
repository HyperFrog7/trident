// Browser input bridge feeding SDL events into the Java client.
(function () {
  const SCANCODE = {
    KeyA: 4, KeyB: 5, KeyC: 6, KeyD: 7, KeyE: 8, KeyF: 9, KeyG: 10, KeyH: 11,
    KeyI: 12, KeyJ: 13, KeyK: 14, KeyL: 15, KeyM: 16, KeyN: 17, KeyO: 18, KeyP: 19,
    KeyQ: 20, KeyR: 21, KeyS: 22, KeyT: 23, KeyU: 24, KeyV: 25, KeyW: 26, KeyX: 27,
    KeyY: 28, KeyZ: 29,
    Digit1: 30, Digit2: 31, Digit3: 32, Digit4: 33, Digit5: 34, Digit6: 35, Digit7: 36,
    Digit8: 37, Digit9: 38, Digit0: 39,
    Enter: 40, Escape: 41, Backspace: 42, Tab: 43, Space: 44, Minus: 45, Equal: 46,
    BracketLeft: 47, BracketRight: 48, Backslash: 49, Semicolon: 51, Quote: 52,
    Backquote: 53, Comma: 54, Period: 55, Slash: 56, CapsLock: 57,
    F1: 58, F2: 59, F3: 60, F4: 61, F5: 62, F6: 63, F7: 64, F8: 65, F9: 66, F10: 67,
    F11: 68, F12: 69, PrintScreen: 70, ScrollLock: 71, Pause: 72, Insert: 73, Home: 74,
    PageUp: 75, Delete: 76, End: 77, PageDown: 78,
    ArrowRight: 79, ArrowLeft: 80, ArrowDown: 81, ArrowUp: 82, NumLock: 83,
    NumpadDivide: 84, NumpadMultiply: 85, NumpadSubtract: 86, NumpadAdd: 87,
    NumpadEnter: 88, Numpad1: 89, Numpad2: 90, Numpad3: 91, Numpad4: 92,
    Numpad5: 93, Numpad6: 94, Numpad7: 95, Numpad8: 96, Numpad9: 97, Numpad0: 98,
    NumpadDecimal: 99, IntlBackslash: 100, ContextMenu: 101, NumpadEqual: 103,
    F13: 104, F14: 105, F15: 106, F16: 107, F17: 108, F18: 109, F19: 110,
    F20: 111, F21: 112, F22: 113, F23: 114, F24: 115,
    ControlLeft: 224, ShiftLeft: 225, AltLeft: 226, MetaLeft: 227,
    ControlRight: 228, ShiftRight: 229, AltRight: 230, MetaRight: 231
  };
  const PRINTABLE_KEYS = {
    Enter: 13, Escape: 27, Backspace: 8, Tab: 9, Space: 32,
    Minus: 45, Equal: 61, BracketLeft: 91, BracketRight: 93, Backslash: 92,
    Semicolon: 59, Quote: 39, Backquote: 96, Comma: 44, Period: 46, Slash: 47
  };
  function keyFromScancode(scancode, shifted) {
    if (scancode >= 4 && scancode <= 29) {
      const letter = String.fromCharCode(97 + (scancode - 4));
      return shifted ? letter.toUpperCase().charCodeAt(0) : letter.charCodeAt(0);
    }
    if (scancode >= 30 && scancode <= 39) {
      const digit = scancode === 39 ? 48 : 49 + (scancode - 30);
      if (shifted) {
        const map = { 49: 33, 50: 64, 51: 35, 52: 36, 53: 37, 54: 94, 55: 38, 56: 42, 57: 40, 48: 41 };
        return map[digit];
      }
      return digit;
    }
    if (scancode === 40) return 13;
    if (scancode === 41) return 27;
    if (scancode === 42) return 8;
    if (scancode === 43) return 9;
    if (scancode === 44) return 32;
    if (scancode >= 45 && scancode <= 56) {
      const plain = [45, 61, 91, 93, 92, 35, 59, 39, 96, 44, 46, 47][scancode - 45];
      if (!shifted) return plain;
      const shiftedMap = { 45: 95, 61: 43, 91: 123, 93: 125, 92: 124, 35: 126, 59: 58, 39: 34, 96: 126, 44: 60, 46: 62, 47: 63 };
      return shiftedMap[plain];
    }
    return (0x40000000 | scancode) >>> 0;
  }

  function canvasPoint(event) {
    const canvas = document.getElementById("trident-canvas") || document.querySelector("canvas");
    if (!canvas) return { x: event.clientX, y: event.clientY };
    const rect = canvas.getBoundingClientRect();
    return {
      x: (event.clientX - rect.left) * (canvas.width / Math.max(1, rect.width)),
      y: (event.clientY - rect.top) * (canvas.height / Math.max(1, rect.height))
    };
  }

  function install(bridge, canvasProvider) {
    // The data pack loads in the background once the title screen is usable.
    // Hold input for that short window, then replay it in order so a click
    // right at title-ready still lands on the screen the player saw.
    const directBridge = bridge;
    const pending = [];
    bridge = new Proxy(directBridge, {
      get(target, property) {
        const value = target[property];
        if (typeof value !== "function") return value;
        return function (...args) {
          const status = window.__tridentStatus;
          if (window.__tridentPackDeferredReady !== true && status && status.titleReady === "true") {
            if (pending.length < 4096) pending.push([value, target, args]);
            return undefined;
          }
          return value.apply(target, args);
        };
      }
    });
    function flushPending() {
      while (pending.length) {
        const [value, target, args] = pending.shift();
        try { value.apply(target, args); } catch (error) { console.error(error); }
      }
    }
    window.addEventListener("trident-pack-settled", () => {
      window.__tridentPackDeferredReady = true;
      flushPending();
    });
    let lastX = 0, lastY = 0;
    let locked = false;
    window.addEventListener("keydown", event => {
      const scancode = SCANCODE[event.code];
      if (!scancode) return;
      const key = keyFromScancode(scancode, event.shiftKey);
      bridge.key(1, scancode, key, event.repeat, event.shiftKey, event.ctrlKey, event.altKey, event.metaKey);
      if (["Tab", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11"].includes(event.code)) {
        event.preventDefault();
      }
    });
    window.addEventListener("keyup", event => {
      const scancode = SCANCODE[event.code];
      if (!scancode) return;
      const key = keyFromScancode(scancode, event.shiftKey);
      bridge.key(0, scancode, key, false, event.shiftKey, event.ctrlKey, event.altKey, event.metaKey);
    });
    window.addEventListener("blur", () => bridge.focus(false));
    window.addEventListener("focus", () => bridge.focus(true));
    window.addEventListener("resize", () => {
      const canvas = canvasProvider();
      if (canvas) bridge.resize(canvas.width, canvas.height);
    });
    const target = document.body;
    target.addEventListener("mousemove", event => {
      if (locked) {
        bridge.mouseMove(lastX, lastY, event.movementX || 0, event.movementY || 0);
        return;
      }
      const p = canvasPoint(event);
      bridge.mouseMove(p.x, p.y, p.x - lastX, p.y - lastY);
      lastX = p.x;
      lastY = p.y;
    });
    target.addEventListener("mousedown", event => {
      const p = canvasPoint(event);
      lastX = p.x;
      lastY = p.y;
      bridge.mouseMove(p.x, p.y, 0, 0);
      bridge.mouseButton(event.button + 1, 1, event.shiftKey, event.ctrlKey, event.altKey, event.metaKey);
      const canvas = canvasProvider();
      if (canvas && !locked && bridge.relativeMouse && bridge.relativeMouse() && window.tridentRequestPointerLock) {
        window.tridentRequestPointerLock();
      }
      event.preventDefault();
    });
    window.addEventListener("mouseup", event => {
      bridge.mouseButton(event.button + 1, 0, event.shiftKey, event.ctrlKey, event.altKey, event.metaKey);
    });
    target.addEventListener("wheel", event => {
      bridge.mouseWheel(event.deltaX / 100, -event.deltaY / 100);
      event.preventDefault();
    }, { passive: false });
    target.addEventListener("contextmenu", event => event.preventDefault());
    document.addEventListener("pointerlockchange", () => {
      locked = document.pointerLockElement != null;
      if (!locked) bridge.focus(false);
    });
    // Text input arrives through a hidden textarea so the browser gives us IME and dead keys.
    const input = document.createElement("textarea");
    input.id = "trident-text-input";
    input.autocapitalize = "off";
    input.autocomplete = "off";
    input.spellcheck = false;
    input.style.cssText = "position:fixed;left:-1000px;top:0;width:1px;height:1px;opacity:0;";
    document.body.appendChild(input);
    input.addEventListener("input", () => {
      const value = input.value;
      input.value = "";
      if (value) bridge.text(value);
    });
    input.addEventListener("paste", event => {
      const text = event.clipboardData && event.clipboardData.getData("text/plain");
      if (text) {
        input.value = text;
        event.preventDefault();
      }
    });
    window.tridentFocusTextInput = () => input.focus({ preventScroll: true });
    window.tridentRequestPointerLock = () => {
      const canvas = canvasProvider();
      if (canvas && canvas.requestPointerLock) {
        try { canvas.requestPointerLock(); } catch (e) { /* ignored */ }
      }
    };
  }
  window.tridentInstallInput = install;
})();
