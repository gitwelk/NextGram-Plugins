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
  function divider(options = {}) {
    return { type: "divider", ...options };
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
  function commandSuccess(value) {
    return { ok: true, value };
  }
  function commandFailure(code, message, retryAfterMs) {
    return retryAfterMs === void 0 ? { ok: false, code, message } : { ok: false, code, message, retryAfterMs };
  }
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
  var DURATION_MIN_MS = 3e4;
  var DURATION_MAX_MS = 366 * 24 * 60 * 60 * 1e3;
  var DURATION_UNITS = {
    s: 1e3,
    m: 6e4,
    h: 36e5,
    d: 864e5,
    w: 6048e5
  };
  function parseDuration(input, bounds = {}) {
    const minMs = bounds.minMs ?? DURATION_MIN_MS;
    const maxMs = bounds.maxMs ?? DURATION_MAX_MS;
    if (minMs > maxMs) {
      return commandFailure("E_DURATION", "duration bounds are invalid");
    }
    const value = typeof input === "string" ? input.trim().toLowerCase() : "";
    const match = /^(\d+)([smhdw])$/.exec(value);
    if (match === null) {
      return commandFailure("E_DURATION", "duration must look like 30m, 2h, 5d or 1w");
    }
    const amount = Number(match[1]);
    const unit = DURATION_UNITS[match[2] ?? ""];
    if (unit === void 0 || !Number.isSafeInteger(amount)) {
      return commandFailure("E_DURATION", "duration must look like 30m, 2h, 5d or 1w");
    }
    const durationMs = amount * unit;
    if (!Number.isSafeInteger(durationMs) || durationMs < minMs || durationMs > maxMs) {
      return commandFailure("E_DURATION", `duration must be between ${formatDuration(minMs)} and ${formatDuration(maxMs)}`);
    }
    return commandSuccess(durationMs);
  }
  function formatDuration(durationMs) {
    const units = [
      [6048e5, "w"],
      [864e5, "d"],
      [36e5, "h"],
      [6e4, "m"],
      [1e3, "s"]
    ];
    for (const [unitMs, suffix] of units) {
      if (durationMs % unitMs === 0) {
        return `${durationMs / unitMs}${suffix}`;
      }
    }
    return `${Math.max(0, Math.round(durationMs))}ms`;
  }

  // src/index.ts
  var COMMANDS = /* @__PURE__ */ new Set(["mute", "unmute", "ban", "unban", "kick", "help"]);
  var KEYS = {
    enabled: "enabled",
    defaultMute: "default_mute",
    adminsOnly: "admins_only",
    muteText: "text_mute",
    unmuteText: "text_unmute",
    banText: "text_ban",
    banDurationText: "text_ban_duration",
    unbanText: "text_unban",
    kickText: "text_kick",
    errorText: "text_error",
    rightsText: "text_rights",
    adminsOnlyText: "text_admins_only",
    targetText: "text_target",
    durationText: "text_duration",
    selfText: "text_self"
  };
  var DEFAULTS = {
    enabled: true,
    defaultMute: "1h",
    adminsOnly: true,
    muteText: "User {user} muted for {duration}",
    unmuteText: "User {user} unmuted",
    banText: "User {user} banned",
    banDurationText: "User {user} banned for {duration}",
    unbanText: "User {user} unbanned",
    kickText: "User {user} kicked",
    errorText: "Error: {error}",
    rightsText: "You cannot restrict members in this chat.",
    adminsOnlyText: "Only chat admins can run commands.",
    targetText: "Reply to a message, mention a member or pass a user id.",
    durationText: "Duration must look like 30m, 2h, 5d or 1w.",
    selfText: "Choose another member, not the command sender."
  };
  var HELP_TEXT = [
    "Warden commands:",
    ".mute [duration] - mute the replied or mentioned member",
    ".unmute - remove a mute",
    ".ban [duration] - ban a member",
    ".unban - remove a ban",
    ".kick - remove a member"
  ].join("\n");
  function titled(node, title) {
    return Object.assign({}, node, { text: title });
  }
  function settingsScreen() {
    return column({
      style: { padding: 16, gap: 8 },
      children: [
        titled(toggle(DEFAULTS.enabled, { key: KEYS.enabled }), "Enabled"),
        textField(DEFAULTS.defaultMute, {
          key: KEYS.defaultMute,
          placeholder: "Default mute duration"
        }),
        titled(toggle(DEFAULTS.adminsOnly, { key: KEYS.adminsOnly }), "Only admins can run commands"),
        divider(),
        text("Reply messages"),
        textField(DEFAULTS.muteText, { key: KEYS.muteText, placeholder: "Mute" }),
        textField(DEFAULTS.unmuteText, { key: KEYS.unmuteText, placeholder: "Unmute" }),
        textField(DEFAULTS.banText, { key: KEYS.banText, placeholder: "Ban" }),
        textField(DEFAULTS.banDurationText, {
          key: KEYS.banDurationText,
          placeholder: "Ban with duration"
        }),
        textField(DEFAULTS.unbanText, { key: KEYS.unbanText, placeholder: "Unban" }),
        textField(DEFAULTS.kickText, { key: KEYS.kickText, placeholder: "Kick" }),
        textField(DEFAULTS.errorText, { key: KEYS.errorText, placeholder: "Error message" }),
        divider(),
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
    const [
      enabled,
      defaultMute,
      adminsOnly,
      muteText,
      unmuteText,
      banText,
      banDurationText,
      unbanText,
      kickText,
      errorText,
      rightsText,
      adminsOnlyText,
      targetText,
      durationText,
      selfText
    ] = await Promise.all([
      readFlag(context, KEYS.enabled, DEFAULTS.enabled),
      readText(context, KEYS.defaultMute, DEFAULTS.defaultMute),
      readFlag(context, KEYS.adminsOnly, DEFAULTS.adminsOnly),
      readText(context, KEYS.muteText, DEFAULTS.muteText),
      readText(context, KEYS.unmuteText, DEFAULTS.unmuteText),
      readText(context, KEYS.banText, DEFAULTS.banText),
      readText(context, KEYS.banDurationText, DEFAULTS.banDurationText),
      readText(context, KEYS.unbanText, DEFAULTS.unbanText),
      readText(context, KEYS.kickText, DEFAULTS.kickText),
      readText(context, KEYS.errorText, DEFAULTS.errorText),
      readText(context, KEYS.rightsText, DEFAULTS.rightsText),
      readText(context, KEYS.adminsOnlyText, DEFAULTS.adminsOnlyText),
      readText(context, KEYS.targetText, DEFAULTS.targetText),
      readText(context, KEYS.durationText, DEFAULTS.durationText),
      readText(context, KEYS.selfText, DEFAULTS.selfText)
    ]);
    return {
      enabled,
      defaultMute,
      adminsOnly,
      muteText,
      unmuteText,
      banText,
      banDurationText,
      unbanText,
      kickText,
      errorText,
      rightsText,
      adminsOnlyText,
      targetText,
      durationText,
      selfText
    };
  }
  async function resetDefaults(context) {
    for (const key of Object.values(KEYS)) {
      await context.storage.remove(key);
    }
  }
  function failure(message) {
    return { ok: false, message };
  }
  function render(template, values) {
    return template.replace(/\{(user|name|duration|error)\}/g, (_match, key) => {
      const value = values[key];
      return value === void 0 ? "" : String(value);
    }).slice(0, 4096);
  }
  function errorMessage(error) {
    const message = error instanceof Error ? error.message : String(error);
    if (message.includes("E_TIMEOUT")) {
      return "the host did not confirm the action in time; try again or check the chat";
    }
    return message;
  }
  function looksLikeDuration(value) {
    return /^\d+[a-z]+$/i.test(value);
  }
  function defaultMuteMs(settings) {
    const parsed = parseDuration(settings.defaultMute);
    return parsed.ok ? parsed.value : 36e5;
  }
  function expiry(durationMs) {
    return Math.floor((Date.now() + durationMs) / 1e3);
  }
  function parseTarget(value) {
    const cleaned = value.trim();
    if (/^[1-9]\d*$/.test(cleaned)) {
      const userId = Number(cleaned);
      return Number.isSafeInteger(userId) ? { userId } : null;
    }
    const mention = /^@([a-z0-9_]{1,64})$/i.exec(cleaned);
    if (mention === null) {
      return null;
    }
    return { username: (mention[1] ?? "").toLowerCase() };
  }
  async function findMember(env, match) {
    for (let offset = 0; offset < 1e3; offset += 200) {
      const page = await env.chats.getMembers(
        env.message.account,
        env.message.dialogId,
        200,
        offset
      ) ?? [];
      const found = page.find(match);
      if (found !== void 0) {
        return found;
      }
      if (page.length < 200) {
        return void 0;
      }
    }
    return void 0;
  }
  async function findMessage(env, messageId) {
    if (messageId <= 0) {
      return void 0;
    }
    const direct = await env.messages.getMessage(
      env.message.account,
      env.message.dialogId,
      messageId
    );
    if (direct != null) {
      return direct;
    }
    const page = await env.messages.getMessages(
      env.message.account,
      env.message.dialogId,
      200,
      0
    ) ?? [];
    return page.find((item) => item.messageId === messageId);
  }
  async function resolveReplyId(messages, message) {
    const direct = message.replyToMessageId ?? 0;
    if (direct > 0) {
      return direct;
    }
    try {
      const own = await messages.getMessage(message.account, message.dialogId, message.messageId);
      return own?.replyToMessageId ?? 0;
    } catch (error) {
      return 0;
    }
  }
  async function checkGate(env) {
    const permissions = await env.chats.permissions(env.message.account, env.message.dialogId);
    if (!permissions || !permissions.canBan && !permissions.admin) {
      return failure(env.settings.rightsText);
    }
    if (!env.settings.adminsOnly || env.message.outgoing) {
      return { ok: true };
    }
    const sender = await findMember(env, (member) => member.userId === env.message.senderId);
    if (sender === void 0 || !sender.admin && !sender.creator) {
      return failure(env.settings.adminsOnlyText);
    }
    return { ok: true };
  }
  async function resolveTarget(env, argument) {
    if (env.replyToMessageId > 0) {
      const reply = await findMessage(env, env.replyToMessageId);
      if (reply != null && reply.senderId > 0) {
        return approvedTarget(env, { userId: reply.senderId, displayName: reply.senderName });
      }
    }
    if (argument === void 0 || argument === "") {
      return failure(env.settings.targetText);
    }
    const parsed = parseTarget(argument);
    if (parsed === null) {
      return failure(env.settings.targetText);
    }
    if ("userId" in parsed) {
      return approvedTarget(env, { userId: parsed.userId, displayName: String(parsed.userId) });
    }
    const found = await findMember(
      env,
      (member) => member.username.toLowerCase() === parsed.username
    );
    if (found === void 0) {
      return failure(env.settings.targetText);
    }
    return approvedTarget(env, { userId: found.userId, displayName: found.displayName });
  }
  function approvedTarget(env, target) {
    if (target.userId === env.message.senderId) {
      return failure(env.settings.selfText);
    }
    return { ok: true, value: target };
  }
  function splitArgs(args) {
    let target;
    let duration;
    for (const arg of args) {
      if (looksLikeDuration(arg) && duration === void 0) {
        duration = arg;
      } else if (target === void 0) {
        target = arg;
      }
    }
    return { target, duration };
  }
  function normalizeArgs(args) {
    const result = [];
    for (let index = 0; index < args.length; index += 1) {
      const value = args[index] ?? "";
      if (value === "@" && index + 1 < args.length) {
        result.push(`@${args[index + 1] ?? ""}`);
        index += 1;
      } else {
        result.push(value);
      }
    }
    return result;
  }
  function muteSelection(env, args) {
    const { target, duration } = splitArgs(args);
    if (duration !== void 0) {
      const parsed = parseDuration(duration);
      if (!parsed.ok) {
        return failure(env.settings.durationText);
      }
      return { ok: true, value: { target, durationMs: parsed.value } };
    }
    return { ok: true, value: { target, durationMs: defaultMuteMs(env.settings) } };
  }
  function banSelection(env, args) {
    const { target, duration } = splitArgs(args);
    if (duration !== void 0) {
      const parsed = parseDuration(duration);
      if (!parsed.ok) {
        return failure(env.settings.durationText);
      }
      return { ok: true, value: { target, durationMs: parsed.value } };
    }
    return { ok: true, value: { target, durationMs: 0 } };
  }
  async function planMute(env, args) {
    const gate = await checkGate(env);
    if (!gate.ok) {
      return gate;
    }
    const selection = muteSelection(env, args);
    if (!selection.ok) {
      return selection;
    }
    const target = await resolveTarget(env, selection.value.target);
    if (!target.ok) {
      return target;
    }
    const untilDate = expiry(selection.value.durationMs);
    const duration = formatDuration(selection.value.durationMs);
    return {
      ok: true,
      run: async () => {
        await env.admin.muteMember(
          env.message.account,
          env.message.dialogId,
          target.value.userId,
          untilDate
        );
        return render(env.settings.muteText, {
          user: target.value.userId,
          name: target.value.displayName,
          duration
        });
      }
    };
  }
  async function planUnmute(env, args) {
    const gate = await checkGate(env);
    if (!gate.ok) {
      return gate;
    }
    const target = await resolveTarget(env, args[0]);
    if (!target.ok) {
      return target;
    }
    return {
      ok: true,
      run: async () => {
        await env.admin.unmuteMember(
          env.message.account,
          env.message.dialogId,
          target.value.userId
        );
        return render(env.settings.unmuteText, {
          user: target.value.userId,
          name: target.value.displayName
        });
      }
    };
  }
  async function planBan(env, args) {
    const gate = await checkGate(env);
    if (!gate.ok) {
      return gate;
    }
    const selection = banSelection(env, args);
    if (!selection.ok) {
      return selection;
    }
    const target = await resolveTarget(env, selection.value.target);
    if (!target.ok) {
      return target;
    }
    const permanent = selection.value.durationMs === 0;
    const untilDate = permanent ? 0 : expiry(selection.value.durationMs);
    const duration = formatDuration(selection.value.durationMs);
    return {
      ok: true,
      run: async () => {
        await env.admin.banMember(
          env.message.account,
          env.message.dialogId,
          target.value.userId,
          untilDate
        );
        return render(permanent ? env.settings.banText : env.settings.banDurationText, {
          user: target.value.userId,
          name: target.value.displayName,
          duration
        });
      }
    };
  }
  async function planUnban(env, args) {
    const gate = await checkGate(env);
    if (!gate.ok) {
      return gate;
    }
    const target = await resolveTarget(env, args[0]);
    if (!target.ok) {
      return target;
    }
    return {
      ok: true,
      run: async () => {
        await env.admin.unbanMember(
          env.message.account,
          env.message.dialogId,
          target.value.userId
        );
        return render(env.settings.unbanText, {
          user: target.value.userId,
          name: target.value.displayName
        });
      }
    };
  }
  async function planKick(env, args) {
    const gate = await checkGate(env);
    if (!gate.ok) {
      return gate;
    }
    const target = await resolveTarget(env, args[0]);
    if (!target.ok) {
      return target;
    }
    return {
      ok: true,
      run: async () => {
        await env.admin.kickMember(
          env.message.account,
          env.message.dialogId,
          target.value.userId
        );
        return render(env.settings.kickText, {
          user: target.value.userId,
          name: target.value.displayName
        });
      }
    };
  }
  async function planCommand(name, env, args) {
    switch (name) {
      case "mute":
        return planMute(env, args);
      case "unmute":
        return planUnmute(env, args);
      case "ban":
        return planBan(env, args);
      case "unban":
        return planUnban(env, args);
      case "kick":
        return planKick(env, args);
      default:
        return failure("Unknown command.");
    }
  }
  function update(messages, message, value) {
    return messages.editText({
      account: message.account,
      dialogId: message.dialogId,
      messageId: message.messageId,
      text: value.slice(0, 4096)
    });
  }
  var handled = /* @__PURE__ */ new Set();
  function firstHandling(message) {
    const key = `${message.account}:${message.dialogId}:${message.messageId}`;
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
  async function handleMessage(context, message) {
    if (message.secret || message.text == null || !firstHandling(message)) {
      return;
    }
    const token = parseCommand(message.text);
    if (token === null || !COMMANDS.has(token.name)) {
      return;
    }
    const settings = await loadSettings(context);
    if (!settings.enabled) {
      return;
    }
    const [messages, chats, admin] = await Promise.all([
      context.messages(),
      context.chats(),
      context.chatAdmin()
    ]);
    const dialog = await chats.getDialog(message.account, message.dialogId);
    if (!dialog || !dialog.group) {
      return;
    }
    if (token.name === "help") {
      await update(messages, message, HELP_TEXT);
      return;
    }
    const replyToMessageId = await resolveReplyId(messages, message);
    context.logger.info(
      `warden ${token.name}: message=${message.messageId} reply=${replyToMessageId} outgoing=${message.outgoing} dialog=${message.dialogId}`
    );
    const env = { message, replyToMessageId, messages, chats, admin, settings };
    const plan = await planCommand(token.name, env, normalizeArgs(token.args));
    if (!plan.ok) {
      await update(messages, message, plan.message);
      return;
    }
    let finalText;
    try {
      finalText = await plan.run();
    } catch (error) {
      finalText = render(settings.errorText, { error: errorMessage(error) });
    }
    try {
      await update(messages, message, finalText);
    } catch (error) {
      context.logger.error("warden reply edit failed", error);
    }
  }
  async function report(context, message, error) {
    context.logger.error("warden command failed", error);
    try {
      const messages = await context.messages();
      await update(messages, message, render(DEFAULTS.errorText, { error: errorMessage(error) }));
    } catch (nested) {
      context.logger.error("warden error report failed", nested);
    }
  }
  var index_default = definePlugin({
    async onLoad(context) {
      context.contributions.addSettingsEntry({
        id: "warden",
        title: "Warden",
        icon: icons.asset("assets/icon.png"),
        screen: () => settingsScreen(),
        async onAction(action) {
          if (action === "reset") {
            await resetDefaults(context);
          }
        }
      });
      const listener = (message) => handleMessage(context, message).catch((error) => report(context, message, error));
      context.events.on("message_received", (event) => listener(event.message));
      context.events.on("message_sent", (event) => listener(event.message));
    }
  });
})();
