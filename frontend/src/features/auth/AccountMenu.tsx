import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate } from "react-router";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { logout, setAuthNavigator } from "./session";
import { openAuthModal, useAuthStore } from "./store";

const triggerClass =
  "bg-primary text-primary-foreground font-display-action min-h-11 px-4 text-xs hover:bg-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function AccountMenu() {
  const { t } = useTranslation("auth");
  const navigate = useNavigate();
  const status = useAuthStore((state) => state.status);
  const user = useAuthStore((state) => state.user);
  const signedIn = status === "authenticated" && user !== null;

  useEffect(() => {
    setAuthNavigator((to) => {
      void navigate(to);
    });
    return () => setAuthNavigator(null);
  }, [navigate]);

  if (status === "loading") {
    return (
      <span role="status" className="text-muted-foreground font-body inline-flex min-h-11 items-center px-2 text-xs">
        {t("menu.loading")}
      </span>
    );
  }

  if (!signedIn || !user) {
    return (
      <button type="button" className={triggerClass} onClick={() => openAuthModal("login")}>
        {t("menu.signIn")}
      </button>
    );
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger className={`${triggerClass} max-w-48 truncate`} aria-label={t("menu.open", { name: user.fullName })}>
        {user.fullName}
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="bg-popover min-w-48">
        <DropdownMenuLabel className="font-body">{user.fullName}</DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem asChild>
          <Link to="/account" className="font-body min-h-11">
            {t("menu.account")}
          </Link>
        </DropdownMenuItem>
        {user.role === "ADMIN" ? (
          <DropdownMenuItem asChild>
            <Link to="/admin" className="font-body min-h-11">
              {t("menu.admin")}
            </Link>
          </DropdownMenuItem>
        ) : null}
        <DropdownMenuSeparator />
        <DropdownMenuItem
          className="font-body min-h-11"
          onSelect={() => {
            void logout();
          }}
        >
          {t("menu.logOut")}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
