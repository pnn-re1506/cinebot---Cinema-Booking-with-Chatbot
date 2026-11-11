import { describe, expect, it } from "vitest";
import fixture from "../../../../../shared/fixtures/orphan-rule-cases.json";
import { evaluateOrphanRule } from "./orphanRule";

describe("evaluateOrphanRule", () => {
  for (const testCase of fixture.cases) {
    it(`${testCase.id}: ${testCase.description}`, () => {
      expect(evaluateOrphanRule(testCase.rows)).toEqual(testCase.expected);
    });
  }
});
