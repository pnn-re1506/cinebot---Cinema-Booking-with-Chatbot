import { AlertCircle, Film } from "lucide-react";
import { useTranslation } from "react-i18next";
import { Button } from "@/components/ui/button";
import { catalogErrorKey } from "./problem";

export function CatalogEmpty({ message }: { message: string }) {
  return (
    <div className="border-border flex flex-col items-start gap-3 border px-6 py-10">
      <Film aria-hidden="true" className="text-primary" size={18} />
      <p className="font-body text-muted-foreground">{message}</p>
    </div>
  );
}

export function CatalogError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  const { t } = useTranslation("catalog");
  return (
    <div role="alert" className="border-border bg-card flex flex-col items-start gap-4 border px-6 py-8">
      <AlertCircle aria-hidden="true" className="text-danger-text" size={18} />
      <p className="font-body text-danger-text">{t(catalogErrorKey(error))}</p>
      <Button type="button" className="font-display-action h-11" onClick={onRetry}>
        {t("states.retry")}
      </Button>
    </div>
  );
}
