import type { CatalogLanguage } from "@/lib/dates";

export function formatRegion(code: string, language: CatalogLanguage): string {
  try {
    return new Intl.DisplayNames([language], { type: "region" }).of(code) ?? code;
  } catch {
    return code;
  }
}

export function formatSpokenLanguage(code: string, language: CatalogLanguage): string {
  try {
    return new Intl.DisplayNames([language], { type: "language" }).of(code) ?? code;
  } catch {
    return code;
  }
}
