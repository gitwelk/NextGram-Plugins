"use strict";
(() => {
  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/ui.js
  function column(options = {}) {
    return { type: "column", ...options };
  }
  function text(value, options = {}) {
    return { type: "text", text: value, ...options };
  }
  function button(label, options = {}) {
    return { type: "button", text: label, ...options };
  }
  function textField(value, options = {}) {
    return { type: "textField", value, ...options };
  }
  function toggle(value, options = {}) {
    return { type: "switch", value, ...options };
  }

  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/plugin.js
  function definePlugin(plugin) {
    globalThis.__ngp_plugin__ = plugin;
    return plugin;
  }

  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/contributions.js
  var icons = {
    host(name) {
      return { type: "host", name };
    },
    asset(path) {
      return { type: "asset", path };
    }
  };

  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/commands.js
  var COMMAND_PREFIXES = [".", "/"];
  var COMMAND_NAME = /^[a-z0-9_]+$/i;
  function parseCommand(text2, prefixes = COMMAND_PREFIXES) {
    if (typeof text2 !== "string") {
      return null;
    }
    const trimmed = text2.trimStart();
    const prefix = prefixes.find((candidate) => trimmed.startsWith(candidate));
    if (prefix === void 0) {
      return null;
    }
    const body = trimmed.slice(prefix.length).trim();
    if (body === "") {
      return null;
    }
    const [head, ...args] = body.split(/\s+/);
    if (head === void 0) {
      return null;
    }
    const name = (head.split("@")[0] ?? "").toLowerCase();
    if (!COMMAND_NAME.test(name)) {
      return null;
    }
    return { prefix, name, args, raw: body };
  }
  var DURATION_MAX_MS = 366 * 24 * 60 * 60 * 1e3;

  // src/expression.ts
  var MAX_INPUT_LENGTH = 512;
  var MAX_DEPTH = 64;
  var OPERATOR_CHARS = /* @__PURE__ */ new Set(["+", "-", "*", "/", "%", "^"]);
  var ExpressionError = class extends Error {
    constructor(message) {
      super(message);
      this.name = "ExpressionError";
    }
  };
  function normalize(input) {
    return input.replace(/×/g, "*").replace(/÷/g, "/").replace(/−/g, "-").replace(/\*\*/g, "^");
  }
  function operatorFor(char) {
    switch (char) {
      case "+":
        return "add";
      case "-":
        return "subtract";
      case "*":
        return "multiply";
      case "/":
        return "divide";
      case "%":
        return "modulo";
      default:
        return "power";
    }
  }
  function tokenize(source) {
    const tokens = [];
    let index = 0;
    while (index < source.length) {
      const char = source[index] ?? "";
      if (/\s/.test(char)) {
        index += 1;
        continue;
      }
      if (char === "(") {
        tokens.push({ type: "left" });
        index += 1;
        continue;
      }
      if (char === ")") {
        tokens.push({ type: "right" });
        index += 1;
        continue;
      }
      if (OPERATOR_CHARS.has(char)) {
        tokens.push({ type: "operator", value: operatorFor(char) });
        index += 1;
        continue;
      }
      const match = /^(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?/.exec(source.slice(index));
      if (match === null) {
        throw new ExpressionError(`unexpected character "${char}"`);
      }
      const value = Number(match[0]);
      if (!Number.isFinite(value)) {
        throw new ExpressionError("number is out of range");
      }
      tokens.push({ type: "number", value });
      index += match[0].length;
    }
    return tokens;
  }
  var Parser = class {
    constructor(tokens) {
      this.index = 0;
      this.depth = 0;
      this.tokens = tokens;
    }
    parse() {
      const value = this.expression();
      if (this.index !== this.tokens.length) {
        throw new ExpressionError("unexpected token");
      }
      return value;
    }
    expression() {
      let value = this.term();
      for (; ; ) {
        const token = this.peek();
        if (token?.type !== "operator" || token.value !== "add" && token.value !== "subtract") {
          return value;
        }
        this.index += 1;
        const right = this.term();
        value = token.value === "add" ? value + right : value - right;
        this.ensureFinite(value);
      }
    }
    term() {
      let value = this.unary();
      for (; ; ) {
        const token = this.peek();
        if (token?.type !== "operator" || token.value !== "multiply" && token.value !== "divide" && token.value !== "modulo") {
          return value;
        }
        this.index += 1;
        const right = this.unary();
        if ((token.value === "divide" || token.value === "modulo") && right === 0) {
          throw new ExpressionError("division by zero");
        }
        value = token.value === "multiply" ? value * right : token.value === "divide" ? value / right : value % right;
        this.ensureFinite(value);
      }
    }
    unary() {
      const token = this.peek();
      if (token?.type === "operator" && (token.value === "add" || token.value === "subtract")) {
        this.index += 1;
        const value = this.unary();
        return token.value === "subtract" ? -value : value;
      }
      return this.power();
    }
    power() {
      const base = this.primary();
      const token = this.peek();
      if (token?.type !== "operator" || token.value !== "power") {
        return base;
      }
      this.index += 1;
      const exponent = this.unary();
      const value = base ** exponent;
      this.ensureFinite(value);
      return value;
    }
    primary() {
      const token = this.tokens[this.index];
      if (token === void 0) {
        throw new ExpressionError("expression is incomplete");
      }
      if (token.type === "number") {
        this.index += 1;
        return token.value;
      }
      if (token.type === "left") {
        this.index += 1;
        this.depth += 1;
        if (this.depth > MAX_DEPTH) {
          throw new ExpressionError("expression is too deeply nested");
        }
        const value = this.expression();
        const closing = this.tokens[this.index];
        if (closing?.type !== "right") {
          throw new ExpressionError("missing closing parenthesis");
        }
        this.index += 1;
        this.depth -= 1;
        return value;
      }
      throw new ExpressionError("expected a number");
    }
    peek() {
      return this.tokens[this.index];
    }
    ensureFinite(value) {
      if (!Number.isFinite(value)) {
        throw new ExpressionError("result is out of range");
      }
    }
  };
  function evaluateExpression(input) {
    const source = normalize(input.trim());
    if (source === "") {
      throw new ExpressionError("expression is empty");
    }
    if (source.length > MAX_INPUT_LENGTH) {
      throw new ExpressionError("expression is too long");
    }
    const tokens = tokenize(source);
    if (tokens.length === 0) {
      throw new ExpressionError("expression is empty");
    }
    if (!tokens.some((token) => token.type === "number")) {
      throw new ExpressionError("expected a number");
    }
    return new Parser(tokens).parse();
  }
  function formatNumber(value) {
    if (Object.is(value, -0)) {
      return "0";
    }
    return String(Number(value.toPrecision(12)));
  }

  // src/index.ts
  var COMMAND = "calc";
  var DEFAULT_TEMPLATE = "answer: {result}";
  var DEFAULT_ERROR_TEMPLATE = "error: {error}";
  var MAX_REPLY_LENGTH = 4096;
  var KEYS = {
    enabled: "enabled",
    template: "template",
    errorTemplate: "error_template"
  };
  function settingsScreen() {
    return column({
      style: { padding: 16, gap: 8 },
      children: [
        toggle(true, { key: KEYS.enabled, text: "Enabled" }),
        text("Reply template"),
        textField(DEFAULT_TEMPLATE, {
          key: KEYS.template,
          placeholder: "answer: {result}"
        }),
        text("Error template"),
        textField(DEFAULT_ERROR_TEMPLATE, {
          key: KEYS.errorTemplate,
          placeholder: "error: {error}"
        }),
        text("Send .calc 2+2 in any chat. The command message is replaced with the result."),
        text("Supported: + - * / % ^, parentheses, decimals and scientific notation."),
        button("Reset defaults", { onPress: "reset" })
      ]
    });
  }
  async function readText(context, key, fallback) {
    const value = await context.storage.get(key);
    return typeof value === "string" && value.trim() !== "" ? value : fallback;
  }
  async function readFlag(context, key, fallback) {
    const value = await context.storage.get(key);
    return typeof value === "boolean" ? value : fallback;
  }
  async function loadSettings(context) {
    const [enabled, template, errorTemplate] = await Promise.all([
      readFlag(context, KEYS.enabled, true),
      readText(context, KEYS.template, DEFAULT_TEMPLATE),
      readText(context, KEYS.errorTemplate, DEFAULT_ERROR_TEMPLATE)
    ]);
    return { enabled, template, errorTemplate };
  }
  async function resetDefaults(context) {
    for (const key of Object.values(KEYS)) {
      await context.storage.remove(key);
    }
  }
  function render(template, values) {
    return template.replace(/\{(result|expression|error)\}/g, (_match, key) => {
      const value = values[key];
      return value === void 0 ? "" : value;
    }).slice(0, MAX_REPLY_LENGTH);
  }
  function errorText(error) {
    if (error instanceof ExpressionError) {
      return error.message;
    }
    return "cannot evaluate expression";
  }
  var handled = /* @__PURE__ */ new Set();
  function firstHandling(message, source) {
    const key = `${message.account}:${message.dialogId}:${message.messageId}:${source}`;
    if (handled.has(key)) {
      return false;
    }
    handled.add(key);
    if (handled.size > 1024) {
      const oldest = handled.values().next().value;
      if (oldest !== void 0) {
        handled.delete(oldest);
      }
    }
    return true;
  }
  async function update(context, message, value) {
    if (value === message.text) {
      return;
    }
    const messages = await context.messages();
    await messages.editText({
      account: message.account,
      dialogId: message.dialogId,
      messageId: message.messageId,
      text: value
    });
  }
  async function handleMessage(context, message) {
    if (!message.outgoing || message.secret || message.text == null) {
      return;
    }
    const token = parseCommand(message.text);
    if (token === null || token.name !== COMMAND) {
      return;
    }
    const source = token.args.join(" ").trim();
    if (!firstHandling(message, source)) {
      return;
    }
    const settings = await loadSettings(context);
    if (!settings.enabled) {
      return;
    }
    let reply;
    try {
      const result = formatNumber(evaluateExpression(source));
      reply = render(settings.template, { result, expression: source });
    } catch (error) {
      reply = render(settings.errorTemplate, { error: errorText(error), expression: source });
    }
    await update(context, message, reply);
  }
  var index_default = definePlugin({
    async onLoad(context) {
      context.contributions.addSettingsEntry({
        id: "calculator",
        title: "Calculator",
        subtitle: "Inline math in sent messages",
        icon: icons.asset("assets/icon.png"),
        screen: () => settingsScreen(),
        async onAction(action) {
          if (action === "reset") {
            await resetDefaults(context);
          }
        }
      });
      const listener = (message) => handleMessage(context, message).catch((error) => {
        context.logger.error("calculator command failed", error);
      });
      context.events.on("message_sent", (event) => listener(event.message));
      context.events.on("message_edited", (event) => listener(event.message));
    }
  });
})();
