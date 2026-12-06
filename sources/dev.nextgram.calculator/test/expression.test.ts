import assert from "node:assert/strict";
import test from "node:test";
import { evaluateExpression, ExpressionError, formatNumber } from "../src/expression.ts";

test("basic arithmetic", () => {
  assert.equal(evaluateExpression("2+2"), 4);
  assert.equal(evaluateExpression("10 - 3"), 7);
  assert.equal(evaluateExpression("6*7"), 42);
  assert.equal(evaluateExpression("9/2"), 4.5);
  assert.equal(evaluateExpression("10%3"), 1);
});

test("operator precedence", () => {
  assert.equal(evaluateExpression("2+3*4"), 14);
  assert.equal(evaluateExpression("(2+3)*4"), 20);
  assert.equal(evaluateExpression("2^3^2"), 512);
  assert.equal(evaluateExpression("-2^2"), -4);
  assert.equal(evaluateExpression("2^-2"), 0.25);
});

test("decimals and notation", () => {
  assert.equal(evaluateExpression("0.1+0.2"), 0.30000000000000004);
  assert.equal(evaluateExpression(".5*4"), 2);
  assert.equal(evaluateExpression("1e3+1"), 1001);
  assert.equal(evaluateExpression("2**10"), 1024);
  assert.equal(evaluateExpression("6×7"), 42);
  assert.equal(evaluateExpression("8÷2"), 4);
});

test("invalid expressions", () => {
  assert.throws(() => evaluateExpression(""), ExpressionError);
  assert.throws(() => evaluateExpression("2+"), ExpressionError);
  assert.throws(() => evaluateExpression("(2+2"), ExpressionError);
  assert.throws(() => evaluateExpression("2/0"), ExpressionError);
  assert.throws(() => evaluateExpression("abc"), ExpressionError);
});

test("result formatting", () => {
  assert.equal(formatNumber(4), "4");
  assert.equal(formatNumber(0.1 + 0.2), "0.3");
  assert.equal(formatNumber(1 / 3), "0.333333333333");
  assert.equal(formatNumber(-0), "0");
});
