import { useTranslation } from "react-i18next";
import { catalogLanguage, type CatalogLanguage } from "@/lib/dates";

export function useCatalogLanguage(): CatalogLanguage {
  const { i18n } = useTranslation();
  return catalogLanguage(i18n.resolvedLanguage ?? i18n.language);
}
