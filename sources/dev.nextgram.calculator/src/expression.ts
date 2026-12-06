const MAX_INPUT_LENGTH = 512;
const MAX_DEPTH = 64;

const OPERATOR_CHARS = new Set(["+", "-", "*", "/", "%", "^"]);

type Operator = "add" | "subtract" | "multiply" | "divide" | "modulo" | "power";

type Token =
  | { readonly type: "number"; readonly value: number }
  | { readonly type: "operator"; readonly value: Operator }
  | { readonly type: "left"; }
  | { readonly type: "right"; };

export class ExpressionError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ExpressionError";
  }
}

function normalize(input: string): string {
  return input
    .replace(/×/g, "*")
    .replace(/÷/g, "/")
    .replace(/−/g, "-")
    .replace(/\*\*/g, "^");
}

function operatorFor(char: string): Operator {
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

function tokenize(source: string): readonly Token[] {
  const tokens: Token[] = [];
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

class Parser {
  private index = 0;
  private depth = 0;
  private readonly tokens: readonly Token[];

  constructor(tokens: readonly Token[]) {
    this.tokens = tokens;
  }

  parse(): number {
    const value = this.expression();
    if (this.index !== this.tokens.length) {
      throw new ExpressionError("unexpected token");
    }
    return value;
  }

  private expression(): number {
    let value = this.term();
    for (;;) {
      const token = this.peek();
      if (token?.type !== "operator" || (token.value !== "add" && token.value !== "subtract")) {
        return value;
      }
      this.index += 1;
      const right = this.term();
      value = token.value === "add" ? value + right : value - right;
      this.ensureFinite(value);
    }
  }

  private term(): number {
    let value = this.unary();
    for (;;) {
      const token = this.peek();
      if (
        token?.type !== "operator" ||
        (token.value !== "multiply" && token.value !== "divide" && token.value !== "modulo")
      ) {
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

  private unary(): number {
    const token = this.peek();
    if (token?.type === "operator" && (token.value === "add" || token.value === "subtract")) {
      this.index += 1;
      const value = this.unary();
      return token.value === "subtract" ? -value : value;
    }
    return this.power();
  }

  private power(): number {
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

  private primary(): number {
    const token = this.tokens[this.index];
    if (token === undefined) {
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

  private peek(): Token | undefined {
    return this.tokens[this.index];
  }

  private ensureFinite(value: number): void {
    if (!Number.isFinite(value)) {
      throw new ExpressionError("result is out of range");
    }
  }
}

export function evaluateExpression(input: string): number {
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

export function formatNumber(value: number): string {
  if (Object.is(value, -0)) {
    return "0";
  }
  return String(Number(value.toPrecision(12)));
}
