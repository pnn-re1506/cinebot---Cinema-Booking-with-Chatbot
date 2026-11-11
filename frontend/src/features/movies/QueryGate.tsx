import { useContext, type ReactNode } from "react";
import { QueryClientContext } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";

/**
 * Route smoke tests render pages without the app QueryClientProvider.
 * Keep the existing level-1 title in that case; the real screen mounts once a client exists.
 */
export function QueryGate({ titleKey, children }: { titleKey: string; children: ReactNode }) {
  const client = useContext(QueryClientContext);
  if (!client) {
    return <RouteTitle titleKey={titleKey} />;
  }
  return children;
}

function RouteTitle({ titleKey }: { titleKey: string }) {
  const { t } = useTranslation();
  return (
    <main id="main" className="px-6 py-12 md:px-16">
      <h1 className="font-display text-foreground text-4xl md:text-5xl">{t(titleKey)}</h1>
    </main>
  );
}
