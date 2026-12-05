import {
  button,
  column,
  definePlugin,
  divider,
  formatDuration,
  icons,
  parseCommand,
  parseDuration,
  text,
  textField,
  toggle,
  type ChatAdmin,
  type ChatMemberSnapshot,
  type Chats,
  type MessageSnapshot,
  type Messages,
  type PluginContext,
  type UiNode,
} from "@nextgram/plugin";

const COMMANDS = new Set(["mute", "unmute", "ban", "unban", "kick", "help"]);

const KEYS = {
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
  selfText: "text_self",
} as const;

const DEFAULTS = {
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
  selfText: "Choose another member, not the command sender.",
};

const HELP_TEXT = [
  "Warden commands:",
  ".mute [duration] - mute the replied or mentioned member",
  ".unmute - remove a mute",
  ".ban [duration] - ban a member",
  ".unban - remove a ban",
  ".kick - remove a member",
].join("\n");

interface WardenSettings {
  readonly enabled: boolean;
  readonly defaultMute: string;
  readonly adminsOnly: boolean;
  readonly muteText: string;
  readonly unmuteText: string;
  readonly banText: string;
  readonly banDurationText: string;
  readonly unbanText: string;
  readonly kickText: string;
  readonly errorText: string;
  readonly rightsText: string;
  readonly adminsOnlyText: string;
  readonly targetText: string;
  readonly durationText: string;
  readonly selfText: string;
}

interface CommandEnv {
  readonly message: MessageSnapshot;
  readonly replyToMessageId: number;
  readonly messages: Messages;
  readonly chats: Chats;
  readonly admin: ChatAdmin;
  readonly settings: WardenSettings;
}

interface Target {
  readonly userId: number;
  readonly displayName: string;
}

type Result<T> = { readonly ok: true; readonly value: T } | { readonly ok: false; readonly message: string };
type Gate = { readonly ok: true } | { readonly ok: false; readonly message: string };
type Plan = { readonly ok: false; readonly message: string } | { readonly ok: true; readonly run: () => Promise<string> };

interface Selection {
  readonly target: string | undefined;
  readonly durationMs: number;
}

function titled(node: UiNode, title: string): UiNode {
  return Object.assign({}, node, { text: title }) as UiNode;
}

function settingsScreen(): UiNode {
  return column({
    style: { padding: 16, gap: 8 },
    children: [
      titled(toggle(DEFAULTS.enabled, { key: KEYS.enabled }), "Enabled"),
      textField(DEFAULTS.defaultMute, {
        key: KEYS.defaultMute,
        placeholder: "Default mute duration",
      }),
      titled(toggle(DEFAULTS.adminsOnly, { key: KEYS.adminsOnly }), "Only admins can run commands"),
      divider(),
      text("Reply messages"),
      textField(DEFAULTS.muteText, { key: KEYS.muteText, placeholder: "Mute" }),
      textField(DEFAULTS.unmuteText, { key: KEYS.unmuteText, placeholder: "Unmute" }),
      textField(DEFAULTS.banText, { key: KEYS.banText, placeholder: "Ban" }),
      textField(DEFAULTS.banDurationText, {
        key: KEYS.banDurationText,
        placeholder: "Ban with duration",
      }),
      textField(DEFAULTS.unbanText, { key: KEYS.unbanText, placeholder: "Unban" }),
      textField(DEFAULTS.kickText, { key: KEYS.kickText, placeholder: "Kick" }),
      textField(DEFAULTS.errorText, { key: KEYS.errorText, placeholder: "Error message" }),
      divider(),
      button("Reset defaults", { onPress: "reset" }),
    ],
  });
}

async function readText(context: PluginContext, key: string, fallback: string): Promise<string> {
  const value = await context.storage.get<string>(key);
  return typeof value === "string" && value.trim() !== "" ? value : fallback;
}

async function readFlag(context: PluginContext, key: string, fallback: boolean): Promise<boolean> {
  const value = await context.storage.get<boolean>(key);
  return typeof value === "boolean" ? value : fallback;
}

async function loadSettings(context: PluginContext): Promise<WardenSettings> {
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
    selfText,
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
    readText(context, KEYS.selfText, DEFAULTS.selfText),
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
    selfText,
  };
}

async function resetDefaults(context: PluginContext): Promise<void> {
  for (const key of Object.values(KEYS)) {
    await context.storage.remove(key);
  }
}

function failure(message: string): { readonly ok: false; readonly message: string } {
  return { ok: false, message };
}

function render(
  template: string,
  values: { readonly user?: number; readonly name?: string; readonly duration?: string; readonly error?: string },
): string {
  return template
    .replace(/\{(user|name|duration|error)\}/g, (_match, key: string) => {
      const value = values[key as keyof typeof values];
      return value === undefined ? "" : String(value);
    })
    .slice(0, 4_096);
}

function errorMessage(error: unknown): string {
  const message = error instanceof Error ? error.message : String(error);
  if (message.includes("E_TIMEOUT")) {
    return "the host did not confirm the action in time; try again or check the chat";
  }
  return message;
}

function looksLikeDuration(value: string): boolean {
  return /^\d+[a-z]+$/i.test(value);
}

function defaultMuteMs(settings: WardenSettings): number {
  const parsed = parseDuration(settings.defaultMute);
  return parsed.ok ? parsed.value : 3_600_000;
}

function expiry(durationMs: number): number {
  return Math.floor((Date.now() + durationMs) / 1_000);
}

function parseTarget(value: string): { readonly userId: number } | { readonly username: string } | null {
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

async function findMember(
  env: CommandEnv,
  match: (member: ChatMemberSnapshot) => boolean,
): Promise<ChatMemberSnapshot | undefined> {
  for (let offset = 0; offset < 1_000; offset += 200) {
    const page = (await env.chats.getMembers(
      env.message.account,
      env.message.dialogId,
      200,
      offset,
    )) ?? [];
    const found = page.find(match);
    if (found !== undefined) {
      return found;
    }
    if (page.length < 200) {
      return undefined;
    }
  }
  return undefined;
}

async function findMessage(env: CommandEnv, messageId: number): Promise<MessageSnapshot | undefined> {
  if (messageId <= 0) {
    return undefined;
  }
  const direct = await env.messages.getMessage(
    env.message.account,
    env.message.dialogId,
    messageId,
  );
  if (direct != null) {
    return direct;
  }
  const page = (await env.messages.getMessages(
    env.message.account,
    env.message.dialogId,
    200,
    0,
  )) ?? [];
  return page.find((item) => item.messageId === messageId);
}

async function resolveReplyId(messages: Messages, message: MessageSnapshot): Promise<number> {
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

async function checkGate(env: CommandEnv): Promise<Gate> {
  const permissions = await env.chats.permissions(env.message.account, env.message.dialogId);
  if (!permissions || (!permissions.canBan && !permissions.admin)) {
    return failure(env.settings.rightsText);
  }
  if (!env.settings.adminsOnly || env.message.outgoing) {
    return { ok: true };
  }
  const sender = await findMember(env, (member) => member.userId === env.message.senderId);
  if (sender === undefined || (!sender.admin && !sender.creator)) {
    return failure(env.settings.adminsOnlyText);
  }
  return { ok: true };
}

async function resolveTarget(env: CommandEnv, argument: string | undefined): Promise<Result<Target>> {
  if (env.replyToMessageId > 0) {
    const reply = await findMessage(env, env.replyToMessageId);
    if (reply != null && reply.senderId > 0) {
      return approvedTarget(env, { userId: reply.senderId, displayName: reply.senderName });
    }
  }
  if (argument === undefined || argument === "") {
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
    (member) => member.username.toLowerCase() === parsed.username,
  );
  if (found === undefined) {
    return failure(env.settings.targetText);
  }
  return approvedTarget(env, { userId: found.userId, displayName: found.displayName });
}

function approvedTarget(env: CommandEnv, target: Target): Result<Target> {
  if (target.userId === env.message.senderId) {
    return failure(env.settings.selfText);
  }
  return { ok: true, value: target };
}

function splitArgs(args: readonly string[]): { readonly target?: string; readonly duration?: string } {
  let target: string | undefined;
  let duration: string | undefined;
  for (const arg of args) {
    if (looksLikeDuration(arg) && duration === undefined) {
      duration = arg;
    } else if (target === undefined) {
      target = arg;
    }
  }
  return { target, duration };
}

function normalizeArgs(args: readonly string[]): readonly string[] {
  const result: string[] = [];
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

function muteSelection(env: CommandEnv, args: readonly string[]): Result<Selection> {
  const { target, duration } = splitArgs(args);
  if (duration !== undefined) {
    const parsed = parseDuration(duration);
    if (!parsed.ok) {
      return failure(env.settings.durationText);
    }
    return { ok: true, value: { target, durationMs: parsed.value } };
  }
  return { ok: true, value: { target, durationMs: defaultMuteMs(env.settings) } };
}

function banSelection(env: CommandEnv, args: readonly string[]): Result<Selection> {
  const { target, duration } = splitArgs(args);
  if (duration !== undefined) {
    const parsed = parseDuration(duration);
    if (!parsed.ok) {
      return failure(env.settings.durationText);
    }
    return { ok: true, value: { target, durationMs: parsed.value } };
  }
  return { ok: true, value: { target, durationMs: 0 } };
}

async function planMute(env: CommandEnv, args: readonly string[]): Promise<Plan> {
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
        untilDate,
      );
      return render(env.settings.muteText, {
        user: target.value.userId,
        name: target.value.displayName,
        duration,
      });
    },
  };
}

async function planUnmute(env: CommandEnv, args: readonly string[]): Promise<Plan> {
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
        target.value.userId,
      );
      return render(env.settings.unmuteText, {
        user: target.value.userId,
        name: target.value.displayName,
      });
    },
  };
}

async function planBan(env: CommandEnv, args: readonly string[]): Promise<Plan> {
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
        untilDate,
      );
      return render(permanent ? env.settings.banText : env.settings.banDurationText, {
        user: target.value.userId,
        name: target.value.displayName,
        duration,
      });
    },
  };
}

async function planUnban(env: CommandEnv, args: readonly string[]): Promise<Plan> {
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
        target.value.userId,
      );
      return render(env.settings.unbanText, {
        user: target.value.userId,
        name: target.value.displayName,
      });
    },
  };
}

async function planKick(env: CommandEnv, args: readonly string[]): Promise<Plan> {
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
        target.value.userId,
      );
      return render(env.settings.kickText, {
        user: target.value.userId,
        name: target.value.displayName,
      });
    },
  };
}

async function planCommand(name: string, env: CommandEnv, args: readonly string[]): Promise<Plan> {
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

function update(
  messages: Messages,
  message: MessageSnapshot,
  value: string,
): Promise<MessageSnapshot> {
  return messages.editText({
    account: message.account,
    dialogId: message.dialogId,
    messageId: message.messageId,
    text: value.slice(0, 4_096),
  });
}

const handled = new Set<string>();

function firstHandling(message: MessageSnapshot): boolean {
  const key = `${message.account}:${message.dialogId}:${message.messageId}`;
  if (handled.has(key)) {
    return false;
  }
  handled.add(key);
  if (handled.size > 1_024) {
    const oldest = handled.values().next().value;
    if (oldest !== undefined) {
      handled.delete(oldest);
    }
  }
  return true;
}

async function handleMessage(context: PluginContext, message: MessageSnapshot): Promise<void> {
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
    context.chatAdmin(),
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
    `warden ${token.name}: message=${message.messageId} reply=${replyToMessageId} outgoing=${message.outgoing} dialog=${message.dialogId}`,
  );
  const env: CommandEnv = { message, replyToMessageId, messages, chats, admin, settings };
  const plan = await planCommand(token.name, env, normalizeArgs(token.args));
  if (!plan.ok) {
    await update(messages, message, plan.message);
    return;
  }
  let finalText: string;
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

async function report(context: PluginContext, message: MessageSnapshot, error: unknown): Promise<void> {
  context.logger.error("warden command failed", error);
  try {
    const messages = await context.messages();
    await update(messages, message, render(DEFAULTS.errorText, { error: errorMessage(error) }));
  } catch (nested) {
    context.logger.error("warden error report failed", nested);
  }
}

export default definePlugin({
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
      },
    });
    const listener = (message: MessageSnapshot) =>
      handleMessage(context, message).catch((error) => report(context, message, error));
    context.events.on("message_received", (event) => listener(event.message));
    context.events.on("message_sent", (event) => listener(event.message));
  },
});
