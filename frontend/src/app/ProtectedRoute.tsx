import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Navigate, Outlet, useLocation } from "react-router";
import { isAdminArea } from "@/features/auth/model";
import { openAuthModal, useAuthStore } from "@/features/auth/store";

export function ProtectedRoute() {
  const { t } = useTranslation("auth");
  const location = useLocation();
  const status = useAuthStore((state) => state.status);
  const role = useAuthStore((state) => state.user?.role);
  const returnTo = `${location.pathname}${location.search}`;
  const adminArea = isAdminArea(location.pathname);

  useEffect(() => {
    if (status !== "anonymous" || adminArea) {
      return;
    }
    openAuthModal("login", { returnTo });
  }, [adminArea, returnTo, status]);

  if (status === "loading") {
    return (
      <div role="status" aria-live="polite" className="font-body text-muted-foreground px-6 py-8 text-sm">
        {t("guard.loading")}
      </div>
    );
  }

  // AuthProvider has not started. Router tests render without it and still need the page.
  // The provider moves idle → loading before its children render, so the app never stays here.
  if (status === "idle") {
    return <Outlet />;
  }

  if (adminArea) {
    if (role === "ADMIN") {
      return <Outlet />;
    }
    const params = new URLSearchParams({ returnTo });
    return <Navigate to={`/admin/login?${params.toString()}`} replace />;
  }

  if (status !== "authenticated") {
    return <Navigate to="/" replace />;
  }

  return <Outlet />;
}
