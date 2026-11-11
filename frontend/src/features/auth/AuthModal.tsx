import { useTranslation } from "react-i18next";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { LoginForm, RegisterForm } from "./AuthForms";
import { followReturnTo } from "./session";
import { closeAuthModal, setAuthModalTab, useAuthStore } from "./store";

export function AuthModal() {
  const { t } = useTranslation("auth");
  const open = useAuthStore((state) => state.modalOpen);
  const tab = useAuthStore((state) => state.modalTab);

  function finish(): void {
    const returnTo = useAuthStore.getState().returnTo;
    closeAuthModal();
    followReturnTo(returnTo);
  }

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        if (!next) {
          closeAuthModal();
        }
      }}
    >
      <DialogContent
        className="bg-card text-card-foreground sm:max-w-md"
        onOpenAutoFocus={(event) => {
          const root = event.currentTarget;
          if (!(root instanceof HTMLElement)) {
            return;
          }
          const field = root.querySelector("input");
          if (field instanceof HTMLElement) {
            event.preventDefault();
            field.focus();
          }
        }}
      >
        <DialogHeader>
          <DialogTitle className="font-display text-foreground text-3xl leading-[1.1]">
            {t("modal.title")}
          </DialogTitle>
          <DialogDescription className="font-body">{t("modal.description")}</DialogDescription>
        </DialogHeader>
        <Tabs
          value={tab}
          onValueChange={(value) => {
            if (value === "login" || value === "register") {
              setAuthModalTab(value);
            }
          }}
        >
          <TabsList className="grid h-auto w-full grid-cols-2">
            <TabsTrigger value="login" className="font-display-action min-h-11">
              {t("modal.loginTab")}
            </TabsTrigger>
            <TabsTrigger value="register" className="font-display-action min-h-11">
              {t("modal.registerTab")}
            </TabsTrigger>
          </TabsList>
          <TabsContent value="login" className="mt-4">
            <LoginForm idPrefix="auth-login" onAuthenticated={finish} />
          </TabsContent>
          <TabsContent value="register" className="mt-4">
            <RegisterForm idPrefix="auth-register" onAuthenticated={finish} />
          </TabsContent>
        </Tabs>
      </DialogContent>
    </Dialog>
  );
}
