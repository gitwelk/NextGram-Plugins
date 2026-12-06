import {
  button,
  column,
  definePlugin,
  icons,
  parseCommand,
  text,
  textField,
  toggle,
  type MessageSnapshot,
  type PluginContext,
  type UiNode,
} from "@nextgram/plugin";
import { evaluateExpression, ExpressionError, formatNumber } from "./expression.js";

const COMMAND = "calc";
const DEFAULT_TEMPLATE = "answer: {result}";
const DEFAULT_ERROR_TEMPLATE = "error: {error}";
const MAX_REPLY_LENGTH = 4_096;

const KEYS = {
  enabled: "enabled",
  template: "template",
  errorTemplate: "error_template",
} as const;

interface CalculatorSettings {
  readonly enabled: boolean;
  readonly template: string;
  readonly errorTemplate: string;
}

function settingsScreen(): UiNode {
  return column({
    style: { padding: 16, gap: 8 },
    children: [
      toggle(true, { key: KEYS.enabled, text: "Enabled" }),
      text("Reply template"),
      textField(DEFAULT_TEMPLATE, {
        key: KEYS.template,
        placeholder: "answer: {result}",
      }),
      text("Error template"),
      textField(DEFAULT_ERROR_TEMPLATE, {
        key: KEYS.errorTemplate,
        placeholder: "error: {error}",
      }),
      text("Send .calc 2+2 in any chat. The command message is replaced with the result."),
      text("Supported: + - * / % ^, parentheses, decimals and scientific notation."),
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

async function loadSettings(context: PluginContext): Promise<CalculatorSettings> {
  const [enabled, template, errorTemplate] = await Promise.all([
    readFlag(context, KEYS.enabled, true),
    readText(context, KEYS.template, DEFAULT_TEMPLATE),
    readText(context, KEYS.errorTemplate, DEFAULT_ERROR_TEMPLATE),
  ]);
  return { enabled, template, errorTemplate };
}

async function resetDefaults(context: PluginContext): Promise<void> {
  for (const key of Object.values(KEYS)) {
    await context.storage.remove(key);
  }
}

function render(
  template: string,
  values: { readonly result?: string; readonly expression?: string; readonly error?: string },
): string {
  return template
    .replace(/\{(result|expression|error)\}/g, (_match, key: string) => {
      const value = values[key as keyof typeof values];
      return value === undefined ? "" : value;
    })
    .slice(0, MAX_REPLY_LENGTH);
}

function errorText(error: unknown): string {
  if (error instanceof ExpressionError) {
    return error.message;
  }
  return "cannot evaluate expression";
}

const handled = new Set<string>();

function firstHandling(message: MessageSnapshot, source: string): boolean {
  const key = `${message.account}:${message.dialogId}:${message.messageId}:${source}`;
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

async function update(
  context: PluginContext,
  message: MessageSnapshot,
  value: string,
): Promise<void> {
  if (value === message.text) {
    return;
  }
  const messages = await context.messages();
  await messages.editText({
    account: message.account,
    dialogId: message.dialogId,
    messageId: message.messageId,
    text: value,
  });
}

async function handleMessage(context: PluginContext, message: MessageSnapshot): Promise<void> {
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
  let reply: string;
  try {
    const result = formatNumber(evaluateExpression(source));
    reply = render(settings.template, { result, expression: source });
  } catch (error) {
    reply = render(settings.errorTemplate, { error: errorText(error), expression: source });
  }
  await update(context, message, reply);
}

export default definePlugin({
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
      },
    });
    const listener = (message: MessageSnapshot) =>
      handleMessage(context, message).catch((error) => {
        context.logger.error("calculator command failed", error);
      });
    context.events.on("message_sent", (event) => listener(event.message));
    context.events.on("message_edited", (event) => listener(event.message));
  },
});
