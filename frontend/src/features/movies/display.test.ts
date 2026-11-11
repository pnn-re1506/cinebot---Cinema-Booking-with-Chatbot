import { describe, expect, it } from "vitest";
import { formatRegion, formatSpokenLanguage } from "./display";

describe("catalogue display names", () => {
  it.each(["vi", "en"] as const)("names countries and languages in %s", (language) => {
    const regions = new Intl.DisplayNames([language], { type: "region" });
    const languages = new Intl.DisplayNames([language], { type: "language" });
    expect(formatRegion("US", language)).toBe(regions.of("US"));
    expect(formatRegion("VN", language)).toBe(regions.of("VN"));
    expect(formatSpokenLanguage("en", language)).toBe(languages.of("en"));
    expect(formatSpokenLanguage("vi", language)).toBe(languages.of("vi"));
  });
});
