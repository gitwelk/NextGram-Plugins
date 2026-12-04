"use strict";
(() => {
  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/ui.js
  function column(options = {}) {
    return { type: "column", ...options };
  }
  function text(value, options = {}) {
    return { type: "text", text: value, ...options };
  }
  function select(value, choices, options = {}) {
    return { type: "select", value, options: choices, ...options };
  }
  function divider(options = {}) {
    return { type: "divider", ...options };
  }

  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/plugin.js
  function definePlugin(plugin) {
    globalThis.__ngp_plugin__ = plugin;
    return plugin;
  }

  // ../../../NextGram-android/nextgram-plugin-ts/packages/plugin/dist/appearance.js
  var AvatarShape = {
    Circle: 0,
    Squircle: 1,
    Rounded: 2,
    Square: 3,
    ExtraSmall: 4,
    Small: 5,
    Medium: 6,
    Large: 7,
    ExtraLarge: 8,
    Arch: 9,
    Leaf: 10,
    Diamond: 11,
    Pentagon: 12,
    Hexagon: 13,
    Flower: 14,
    Cookie: 15,
    Clover: 16,
    Burst: 17
  };

  // src/index.ts
  var STORAGE_KEY = "shape";
  var SELECTION_KEY = "shape-label";
  var DEFAULT_SHAPE = AvatarShape.Squircle;
  var SHAPES = [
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
    { id: AvatarShape.Burst, label: "Burst" }
  ];
  var context = null;
  var shape = DEFAULT_SHAPE;
  function entryFor(value) {
    return SHAPES.find((entry) => entry.id === value);
  }
  function normalize(value) {
    if (typeof value === "number" && Number.isInteger(value) && value >= AvatarShape.Circle && value <= AvatarShape.Burst) {
      return value;
    }
    if (typeof value === "string") {
      const entry = SHAPES.find((item) => item.label === value);
      if (entry !== void 0) {
        return entry.id;
      }
    }
    return DEFAULT_SHAPE;
  }
  function labelFor(value) {
    const entry = entryFor(value);
    return entry !== void 0 ? entry.label : "Squircle";
  }
  function buildScreen() {
    const choices = SHAPES.map((entry) => ({ label: entry.label, value: entry.label }));
    const options = { key: SELECTION_KEY, text: "Shape" };
    return column({
      style: { padding: 16, gap: 4 },
      children: [
        text("Avatar shape", { style: { fontSize: 20, fontWeight: "bold" } }),
        text("Applies to profile photos and initials across NextGram."),
        divider(),
        select(labelFor(shape), choices, options),
        divider()
      ]
    });
  }
  async function apply(target, value) {
    await target.appearance.setAvatarShape(value);
  }
  async function selectShape(value) {
    if (context === null) {
      return;
    }
    shape = value;
    await context.storage.set(STORAGE_KEY, value);
    await apply(context, value);
  }
  var index_default = definePlugin({
    async onLoad(ctx) {
      context = ctx;
      shape = normalize(await ctx.storage.get(STORAGE_KEY));
      await apply(ctx, shape);
      ctx.contributions.addSettingsEntry({
        id: "avatar-shapes",
        title: "Avatar Shapes",
        subtitle: "Material Design 3 avatar shapes",
        screen: buildScreen,
        async onAction(action) {
          if (action !== SELECTION_KEY) {
            return;
          }
          const selected = await ctx.storage.get(SELECTION_KEY);
          await selectShape(normalize(selected));
        }
      });
    },
    async onStart() {
      if (context !== null) {
        await apply(context, shape);
      }
    },
    onUnload() {
      context = null;
    }
  });
})();
