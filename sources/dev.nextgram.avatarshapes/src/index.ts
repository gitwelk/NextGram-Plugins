import {
  AvatarShape,
  button,
  column,
  definePlugin,
  divider,
  text,
  type PluginContext,
} from "@nextgram/plugin";

const STORAGE_KEY = "shape";
const DEFAULT_SHAPE: AvatarShape = AvatarShape.Squircle;

interface ShapeEntry {
  readonly id: AvatarShape;
  readonly label: string;
}

const SHAPES: readonly ShapeEntry[] = [
  { id: AvatarShape.Circle, label: "Circle" },
  { id: AvatarShape.Squircle, label: "Squircle" },
  { id: AvatarShape.Rounded, label: "Rounded" },
  { id: AvatarShape.Square, label: "Square" },
  { id: AvatarShape.ExtraSmall, label: "Extra small" },
  { id: AvatarShape.Small, label: "Small" },
  { id: AvatarShape.Medium, label: "Medium" },
  { id: AvatarShape.Large, label: "Large" },
  { id: AvatarShape.ExtraLarge, label: "Extra large" },
  { id: AvatarShape.Arch, label: "Arch" },
  { id: AvatarShape.Leaf, label: "Leaf" },
  { id: AvatarShape.Diamond, label: "Diamond" },
  { id: AvatarShape.Pentagon, label: "Pentagon" },
  { id: AvatarShape.Hexagon, label: "Hexagon" },
  { id: AvatarShape.Flower, label: "Flower" },
  { id: AvatarShape.Cookie, label: "Cookie" },
  { id: AvatarShape.Clover, label: "Clover" },
  { id: AvatarShape.Burst, label: "Burst" },
];

let context: PluginContext | null = null;
let shape: AvatarShape = DEFAULT_SHAPE;

function normalize(value: unknown): AvatarShape {
  if (
    typeof value === "number" &&
    Number.isInteger(value) &&
    value >= AvatarShape.Circle &&
    value <= AvatarShape.Burst
  ) {
    return value as AvatarShape;
  }
  return DEFAULT_SHAPE;
}

function actionFor(id: AvatarShape): string {
  return `shape:${id}`;
}

function buildScreen() {
  const rows = SHAPES.map((entry) => {
    const label = entry.id === shape ? `✓ ${entry.label}` : entry.label;
    return button(label, { key: actionFor(entry.id), onPress: actionFor(entry.id) });
  });
  return column({
    style: { padding: 16, gap: 4 },
    children: [
      text("Avatar shape", { style: { fontSize: 20, fontWeight: "bold" } }),
      text("Applies to profile photos and initials across NextGram."),
      divider(),
      ...rows,
      divider(),
      button("Reset to default", { key: "reset", onPress: "reset" }),
    ],
  });
}

async function apply(target: PluginContext, value: AvatarShape): Promise<void> {
  await target.appearance.setAvatarShape(value);
}

async function selectShape(value: AvatarShape): Promise<void> {
  if (context === null) {
    return;
  }
  shape = value;
  await context.storage.set(STORAGE_KEY, value);
  await apply(context, value);
}

export default definePlugin({
  async onLoad(ctx) {
    context = ctx;
    shape = normalize(await ctx.storage.get<number>(STORAGE_KEY));
    await apply(ctx, shape);
    ctx.contributions.addSettingsEntry({
      id: "avatar-shapes",
      title: "Avatar Shapes",
      subtitle: "Material Design 3 avatar shapes",
      screen: buildScreen,
      onAction(action) {
        if (action === "reset") {
          return selectShape(DEFAULT_SHAPE);
        }
        const match = /^shape:(\d+)$/.exec(action);
        if (match !== null) {
          return selectShape(normalize(Number(match[1])));
        }
        return undefined;
      },
    });
  },
  async onStart() {
    if (context !== null) {
      await apply(context, shape);
    }
  },
  onUnload() {
    context = null;
  },
});
