import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { useLocation, useNavigate } from "react-router";
import { LoginForm } from "@/features/auth/AuthForms";
import { sanitizeAdminReturnTo } from "@/features/auth/model";
import { useAuthStore } from "@/features/auth/store";

export function AdminLoginPage() {
  const { t } = useTranslation("auth");
  const status = useAuthStore((state) => state.status);
  const role = useAuthStore((state) => state.user?.role);
  const [rejected, setRejected] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const returnTo = sanitizeAdminReturnTo(new URLSearchParams(location.search).get("returnTo"));
  const redirecting = status === "authenticated" && role === "ADMIN";

  useEffect(() => {
    if (redirecting) {
      void navigate(returnTo, { replace: true });
    }
  }, [navigate, redirecting, returnTo]);

  return (
    <main id="main" className="bg-background flex min-h-svh items-center justify-center px-6 py-12">
      <div className="border-border bg-card w-full max-w-md border p-6 md:p-8">
        <h1 className="font-display text-foreground text-4xl leading-[1.1]">{t("adminLogin.title")}</h1>
        {status === "loading" || redirecting ? (
          <p role="status" className="font-body text-muted-foreground mt-4 text-sm">
            {t("guard.loading")}
          </p>
        ) : (
          <>
            <p className="font-body text-muted-foreground mt-4">{t("adminLogin.demoCredentials")}</p>
            {rejected ? (
              <p role="alert" className="text-destructive font-body mt-4 text-sm">
                {t("adminLogin.notAuthorised")}
              </p>
            ) : null}
            <div className="mt-6">
              <LoginForm
                idPrefix="admin-login"
                onAuthenticated={(user) => {
                  if (user.role !== "ADMIN") {
                    setRejected(true);
                    return;
                  }
                  void navigate(returnTo, { replace: true });
                }}
              />
            </div>
          </>
        )}
      </div>
    </main>
  );
}
