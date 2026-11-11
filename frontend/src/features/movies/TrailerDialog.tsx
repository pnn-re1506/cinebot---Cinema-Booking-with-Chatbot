import { useTranslation } from "react-i18next";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";

export function TrailerDialog({
  youtubeId,
  title,
  open,
  onOpenChange,
}: {
  youtubeId: string | null;
  title: string;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const { t } = useTranslation("catalog");
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="border-border bg-popover sm:max-w-3xl">
        <DialogHeader>
          <DialogTitle className="font-display text-2xl text-foreground">{title}</DialogTitle>
          <DialogDescription className="sr-only">{t("movie.trailer")}</DialogDescription>
        </DialogHeader>
        <div className="bg-muted aspect-video">
          {open && youtubeId ? (
            <iframe
              className="h-full w-full"
              title={t("movie.trailerFrame", { title })}
              src={`https://www.youtube-nocookie.com/embed/${encodeURIComponent(youtubeId)}`}
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
              allowFullScreen
            />
          ) : null}
        </div>
      </DialogContent>
    </Dialog>
  );
}
